package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.domain.Block
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/** Active content, media and layout that never becomes reading text (RNF-13, MVP scope). */
private const val DROPPED_ELEMENTS =
    "script, style, noscript, template, img, picture, svg, math, video, audio, canvas, " +
        "object, embed, iframe, table, form, button, input, select, textarea"

/** Tokens that mark where a printed page began (EPUB 3 structural semantics, DPUB-ARIA). */
private const val PAGE_BREAK_EPUB_TYPE = "pagebreak"
private const val PAGE_BREAK_ROLE = "doc-pagebreak"

/** Separator of token-list attributes such as `epub:type` and `role`. */
private val attributeTokenSeparator = Regex("\\s+")

/** XHTML heading level → model level; levels below 3 read as 3. */
private val headingLevels =
    mapOf("h1" to 1, "h2" to 2, "h3" to 3, "h4" to 3, "h5" to 3, "h6" to 3)

/** Elements whose whole text is read as blocks of one kind, whatever they hold. */
private val textBlockFactories: Map<String, (String) -> Block> =
    mapOf("p" to Block::Paragraph, "pre" to Block::Paragraph, "blockquote" to Block::Quote)

private val listTags = setOf("ul", "ol")

/** Wrappers whose children are read one by one; loose text inside them becomes paragraphs. */
private val containerTags =
    setOf(
        "body",
        "div",
        "section",
        "article",
        "main",
        "header",
        "footer",
        "aside",
        "nav",
        "figure",
        "figcaption",
        "dl",
        "dt",
        "dd",
        "address",
        "center",
        "hgroup",
        "details",
        "summary",
    )

/**
 * Reads the XHTML of one EPUB content document into document model blocks.
 *
 * Parsing is lenient (jsoup's HTML parser), so malformed markup and HTML entities undefined in
 * XML still read. Nothing is executed: scripts, styles, images, tables and forms are removed
 * before reading, as are printed page-break markers (their page numbers are not reading text),
 * and inline markup is reduced to its text. `h1`–`h6` become headings 1..3, `p`/`pre`
 * paragraphs, `blockquote` quotes: one for each paragraph, heading or list item inside it (in
 * all of them a `br` starts a new block: one per verse line), `ul`/`ol` list items with their
 * nesting depth and `hr` a separator. Loose text inside wrappers such as `div` becomes
 * paragraphs, and inline elements that end up wrapping blocks (misnested or self-closed `a`) are
 * read as wrappers.
 */
object XhtmlBlockReader : TextBlockReader {
    override fun read(text: String): List<Block> = readDocument(text).blocks

    /** Like [read], also telling at which block each element `id` starts (TOC fragments). */
    fun readDocument(text: String): XhtmlDocumentBlocks {
        val body = Jsoup.parse(text).body()
        body.select(DROPPED_ELEMENTS).remove()
        body.getAllElements().filter(Element::isPageBreakMarker).forEach(Element::remove)
        val collector = BlockCollector().apply { addContainer(body) }
        return XhtmlDocumentBlocks(
            collector.blocks.toList(),
            collector.blockIndexByElementIdentifier.toMap(),
        )
    }
}

/**
 * The blocks of one XHTML document and where its identified elements start.
 *
 * @property blocks in reading order.
 * @property blockIndexByElementIdentifier element `id` → index in [blocks] of the first block read
 *   at or after that element; `blocks.size` when nothing readable follows it. An `id` inside a
 *   heading, paragraph, quote or list maps to that whole block (or list); when an `id` repeats,
 *   the first element wins.
 */
data class XhtmlDocumentBlocks(
    val blocks: List<Block>,
    val blockIndexByElementIdentifier: Map<String, Int>,
)

/** Accumulates blocks while walking the element tree in reading order. */
private class BlockCollector {
    val blocks = mutableListOf<Block>()
    val blockIndexByElementIdentifier = mutableMapOf<String, Int>()

    /** Reads block children in order; runs of inline content between them become paragraphs. */
    fun addContainer(container: Element) {
        val inlineRun = mutableListOf<Node>()
        container.childNodes().forEach { node ->
            if (node is Element && (node.isBlockLevel() || node.containsBlocks())) {
                addParagraphOf(inlineRun)
                inlineRun.clear()
                addBlock(node)
            } else {
                inlineRun += node
            }
        }
        addParagraphOf(inlineRun)
    }

    private fun addBlock(element: Element) {
        val tag = element.normalName()
        recordIdentifiersOf(element)
        val headingLevel = headingLevels[tag]
        when {
            headingLevel != null -> addHeading(headingLevel, element)
            tag in textBlockFactories ->
                linesOf(listOf(element)).forEach { line ->
                    blocks += textBlockFactories.getValue(tag)(line)
                }
            tag in listTags -> addList(element, depth = 0)
            tag == "li" -> addListItem(element, ordered = false, depth = 0)
            tag == "hr" -> blocks += Block.Separator
            else -> addContainer(element)
        }
    }

    private fun addHeading(
        level: Int,
        element: Element,
    ) {
        val text = readableText(element.text()) ?: return
        // Levels come from headingLevels, always 1..3.
        blocks += Block.Heading.create(level, text).getOrThrow()
    }

    private fun addList(
        list: Element,
        depth: Int,
    ) {
        list.children().filter { child -> child.normalName() == "li" }.forEach { item ->
            addListItem(item, ordered = list.normalName() == "ol", depth = depth)
        }
    }

    /** The item's own text first, then its nested lists one level deeper. */
    private fun addListItem(
        item: Element,
        ordered: Boolean,
        depth: Int,
    ) {
        val (nestedLists, ownContent) =
            item.childNodes().partition { child ->
                child is Element && child.normalName() in listTags
            }
        textOf(ownContent)?.let { text ->
            // depth starts at 0 and only grows, so it is never negative.
            blocks += Block.ListItem.create(text, ordered, depth).getOrThrow()
        }
        nestedLists.filterIsInstance<Element>().forEach { nested -> addList(nested, depth + 1) }
    }

    private fun addParagraphOf(inlineNodes: List<Node>) {
        recordIdentifiers(
            inlineNodes.filterIsInstance<Element>().flatMap(Element::identifiedElements),
        )
        linesOf(inlineNodes).forEach { line -> blocks += Block.Paragraph(line) }
    }

    /**
     * Records the `id`s that start at [element], about to be read as a block: its own for a
     * wrapper, whose children are visited next; also its descendants' for a block read whole.
     */
    private fun recordIdentifiersOf(element: Element) {
        val isReadAsWrapper = element.normalName() in containerTags || !element.isBlockLevel()
        recordIdentifiers(if (isReadAsWrapper) listOf(element) else element.identifiedElements())
    }

    /** Maps the `id` of each element to the next block; earlier positions are kept. */
    private fun recordIdentifiers(elements: List<Element>) {
        elements.forEach { element ->
            element.id().takeIf(String::isNotEmpty)?.let { identifier ->
                blockIndexByElementIdentifier.putIfAbsent(identifier, blocks.size)
            }
        }
    }
}

/** This element and its descendants that have an `id` attribute, in document order. */
private fun Element.identifiedElements(): List<Element> = getElementsByAttribute("id")

/**
 * Whether the element marks a printed page boundary (`epub:type` or `role` holding the page-break
 * token, e.g. `<span epub:type="pagebreak" title="169">169</span>`).
 */
private fun Element.isPageBreakMarker(): Boolean =
    hasToken("epub:type", PAGE_BREAK_EPUB_TYPE) || hasToken("role", PAGE_BREAK_ROLE)

/** Whether the space-separated token list in [attributeName] contains [token] as a whole word. */
private fun Element.hasToken(
    attributeName: String,
    token: String,
): Boolean = token in attr(attributeName).split(attributeTokenSeparator)

private fun Element.isBlockLevel(): Boolean {
    val tag = normalName()
    return tag in headingLevels ||
        tag in textBlockFactories ||
        tag in listTags ||
        tag in containerTags ||
        tag == "li" ||
        tag == "hr"
}

/**
 * Whether an element has block-level descendants. In XHTML `<a id="x"/>` is an empty anchor, but
 * the HTML parser ignores `/>` on non-void elements, so the anchor stays open and wraps the
 * paragraphs after it (Project Gutenberg EPUBs do this). Such inline elements are read as
 * containers so their paragraphs are not merged into one.
 */
private fun Element.containsBlocks(): Boolean =
    children().any { child -> child.isBlockLevel() || child.containsBlocks() }

/** Ends a line while the text is rendered; private use, so it never occurs in books. */
private const val LINE_BREAK_MARKER = '\uE000'

/**
 * Text of sibling nodes split at each `br` and around each block-level element, one entry per
 * non-blank line, so verse keeps its lines and a quote its paragraphs. Leading, trailing and
 * repeated `br` leave no empty lines; inline markup is reduced to its text.
 */
private fun linesOf(nodes: List<Node>): List<String> {
    if (nodes.isEmpty()) return emptyList()
    val wrapper = Element("span")
    nodes.forEach { node -> wrapper.appendChild(node.clone()) }
    wrapper.select("br").forEach { lineBreak ->
        lineBreak.replaceWith(TextNode(LINE_BREAK_MARKER.toString()))
    }
    wrapper.getAllElements().filter(Element::isBlockLevel).forEach { block ->
        block.before(TextNode(LINE_BREAK_MARKER.toString()))
        block.after(TextNode(LINE_BREAK_MARKER.toString()))
    }
    return wrapper.text().split(LINE_BREAK_MARKER).mapNotNull(::readableText)
}

/**
 * Text of sibling nodes as jsoup renders it (spaces between words kept across inline
 * elements, `br` as a space, for headings and list items), or `null` when it is blank.
 */
private fun textOf(nodes: List<Node>): String? {
    if (nodes.isEmpty()) return null
    val wrapper = Element("span")
    nodes.forEach { node -> wrapper.appendChild(node.clone()) }
    return readableText(wrapper.text())
}

/** Normalized text (jsoup already turns no-break spaces into spaces), or `null` if blank. */
private fun readableText(text: String): String? = joinedText(listOf(text))
