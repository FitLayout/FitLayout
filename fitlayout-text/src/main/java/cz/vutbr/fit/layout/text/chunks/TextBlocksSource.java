/**
 * TextBlocksSource.java
 *
 * Created on 22. 12. 2026 by burgetr
 */
package cz.vutbr.fit.layout.text.chunks;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import cz.vutbr.fit.layout.api.AreaConcatenator;
import cz.vutbr.fit.layout.api.AreaUtils;
import cz.vutbr.fit.layout.impl.DefaultTextChunk;
import cz.vutbr.fit.layout.model.Area;
import cz.vutbr.fit.layout.model.Box;
import cz.vutbr.fit.layout.model.Color;
import cz.vutbr.fit.layout.model.Rectangular;
import cz.vutbr.fit.layout.model.Tag;
import cz.vutbr.fit.layout.model.TextChunk;

/**
 * Text blocks: the texts of the leaf areas with the wrapped texts re-assembled from their lines.
 * Since every rendered line is a separate leaf area and the lines of one wrapped text need not
 * share a parent (a wrapped inline element is split into one area per line, siblings of the
 * following content), a block joins consecutive text leaves (document order) that are lines
 * of one wrapped text:
 * <ul>
 * <li>same style (font size, weight, style, colour of the dominant box);</li>
 * <li>the next leaf lies directly below (vertical gap at most 0.6 line height) and starts at the left
 * edge of the block or of the lowest common ancestor (LCA);</li>
 * <li>wrap test: the previous line plus the first word of the next one would not fit into the
 * LCA width, i.e. the browser had to break the line (items stacked one per line fit and are not
 * joined); the lines must not lie in two different block elements under the LCA;</li>
 * <li>no {@code <BR>} between the two lines, unless the line before it ends with a comma (then
 * without the wrap test).</li>
 * </ul>
 * Every block (single-line blocks included) becomes one text chunk; its source areas are the lines.
 * The lines are joined with a space; a line ending with '-' is glued to the next one.
 *
 * @author burgetr
 */
public class TextBlocksSource extends ChunksSource
{
    private static final Pattern WS = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Set<String> BLOCK_TAGS = Set.of("DIV", "P", "LI", "H1", "H2", "H3", "H4", "H5", "H6", "TD",
            "TH", "TR", "UL", "OL", "DL", "DT", "DD", "SECTION", "ARTICLE", "HEADER", "FOOTER", "TABLE",
            "BLOCKQUOTE", "ADDRESS", "FIGURE", "NAV");

    private final AreaConcatenator concatenator;
    private final Map<Area, String> texts;
    private int idcnt;
    private List<TextChunk> chunks;

    /**
     * Creates the source.
     * @param root the root area of the tree
     * @param concatenator the concatenator used for obtaining the texts of the leaf areas
     */
    public TextBlocksSource(Area root, AreaConcatenator concatenator)
    {
        super(root);
        this.concatenator = concatenator;
        this.texts = new IdentityHashMap<>();
    }

    @Override
    public List<TextChunk> getTextChunks()
    {
        if (chunks == null)
        {
            chunks = new ArrayList<>();
            for (List<Area> lines : findBlocks())
                chunks.add(createChunk(lines));
        }
        return chunks;
    }

    /**
     * Finds the text blocks.
     * @return the list of blocks, each block is the list of its line areas in reading order
     */
    public List<List<Area>> findBlocks()
    {
        final List<Area> leaves = new ArrayList<>();
        collectLeaves(getRoot(), leaves);
        final List<List<Area>> blocks = new ArrayList<>();
        boolean brk = false;
        boolean comma = false;
        for (Area a : leaves)
        {
            if (isBr(a))
            {
                comma = !blocks.isEmpty() && rstrip(text(last(last(blocks)))).endsWith(",");
                brk = !comma;
                continue;
            }
            if (!blocks.isEmpty() && !brk)
            {
                final List<Area> cur = last(blocks);
                int blockX = Integer.MAX_VALUE;
                for (Area l : cur)
                    blockX = Math.min(blockX, l.getBounds().getX1());
                if (continues(last(cur), a, blockX, !comma))
                {
                    cur.add(a);
                    comma = false;
                    continue;
                }
            }
            brk = comma = false;
            final List<Area> block = new ArrayList<>();
            block.add(a);
            blocks.add(block);
        }
        return blocks;
    }

    /**
     * Joins the texts of the lines: a space between the lines, a line ending with '-' is glued.
     * @param lines the line texts
     * @return the joined text
     */
    public static String joinLines(List<String> lines)
    {
        final StringBuilder out = new StringBuilder();
        for (String t : lines)
        {
            if (out.length() == 0)
                out.append(t);
            else if (endsWith(out, "-") && !endsWith(out, " -"))
                out.append(t);
            else
                out.append(' ').append(t);
        }
        return out.toString();
    }

    /**
     * Obtains the normalized text of an area (whitespace collapsed, trimmed).
     * @param a the area
     * @return the text
     */
    public String text(Area a)
    {
        return texts.computeIfAbsent(a, x -> WS.matcher(x.getText(concatenator)).replaceAll(" ").strip());
    }

    //=========================================================================================

    private TextChunk createChunk(List<Area> lines)
    {
        Rectangular r = new Rectangular(lines.get(0).getBounds());
        final List<String> ltexts = new ArrayList<>(lines.size());
        for (Area l : lines)
        {
            r = r.union(l.getBounds());
            ltexts.add(text(l));
        }
        final DefaultTextChunk chunk = new DefaultTextChunk(r, lines.get(0));
        chunk.setId(idcnt++);
        chunk.setText(joinLines(ltexts));
        chunk.setSourceAreas(lines);
        for (Area l : lines)
        {
            for (Map.Entry<Tag, Float> entry : l.getTags().entrySet())
            {
                final Float prev = chunk.getTags().get(entry.getKey());
                if (prev == null || prev < entry.getValue())
                    chunk.addTag(entry.getKey(), entry.getValue());
            }
        }
        return chunk;
    }

    private void collectLeaves(Area root, List<Area> dest)
    {
        if (root.isLeaf())
        {
            if (!text(root).isEmpty() || isBr(root))
                dest.add(root);
        }
        else
        {
            for (Area child : root.getChildren())
                collectLeaves(child, dest);
        }
    }

    private boolean continues(Area prev, Area nxt, int blockX, boolean wrap)
    {
        final Rectangular p = prev.getBounds();
        final Rectangular n = nxt.getBounds();
        final int ph = p.getHeight();
        final int nh = n.getHeight();
        if (!sameStyle(prev, nxt) || ph <= 0 || nh <= 0)
            return false;
        final int lh = Math.max(ph, nh);
        if (Math.min(ph, nh) * 1.6 < lh)
            return false; // different line heights
        final int gap = n.getY1() - (p.getY1() + ph);
        if (n.getY1() < p.getY1() + ph * 0.5 || gap > 0.6 * lh)
            return false; // not directly below
        final Area c = lca(prev, nxt);
        if (c == null || c.getBounds().getWidth() <= 0)
            return false;
        final Rectangular cb = c.getBounds();
        if (Math.abs(n.getX1() - blockX) > 3 && Math.abs(n.getX1() - cb.getX1()) > 3)
            return false; // a continuation line starts at the left edge
        if (!wrap)
            return true;
        if (siblingBlocks(c, prev, nxt))
            return false;
        final String ntext = text(nxt);
        final String[] words = WS.split(ntext.strip());
        final int nlen = ntext.codePointCount(0, ntext.length());
        final double firstW = (words.length > 0 && !words[0].isEmpty())
                ? n.getWidth() * (double) words[0].codePointCount(0, words[0].length()) / Math.max(nlen, 1)
                : 0;
        final float fs = nxt.getTextStyle().getFontSize();
        final double space = 0.3 * (fs != 0 ? fs : lh);
        return p.getX1() + p.getWidth() + space + firstW > cb.getX1() + cb.getWidth() - 1;
    }

    private boolean sameStyle(Area a, Area b)
    {
        return Math.abs(a.getTextStyle().getFontSize() - b.getTextStyle().getFontSize()) <= 0.5
                && Math.abs(a.getTextStyle().getFontWeight() - b.getTextStyle().getFontWeight()) < 0.5
                && Math.abs(a.getTextStyle().getFontStyle() - b.getTextStyle().getFontStyle()) < 0.5
                && sameColor(color(a), color(b));
    }

    private static Color color(Area a)
    {
        final Box box = AreaUtils.getDominantBox(a);
        return (box == null) ? null : box.getColor();
    }

    private static boolean sameColor(Color c1, Color c2)
    {
        if (c1 == null || c2 == null)
            return c1 == c2;
        else
            return c1.equals(c2);
    }

    /**
     * The two lines lie in different block elements under their common ancestor: a text does not
     * wrap from one block element into the next.
     */
    private boolean siblingBlocks(Area c, Area prev, Area nxt)
    {
        final Area a = childOnPath(c, prev);
        final Area b = childOnPath(c, nxt);
        return a != null && b != null && a != b && BLOCK_TAGS.contains(tag(a)) && BLOCK_TAGS.contains(tag(b));
    }

    /** The child of c on the path from c down to the area a. */
    private static Area childOnPath(Area c, Area a)
    {
        Area prev = a;
        for (Area p = a.getParent(); p != null; p = p.getParent())
        {
            if (p == c)
                return prev;
            prev = p;
        }
        return null;
    }

    /** The lowest common ancestor-or-self of two areas. */
    private static Area lca(Area a, Area b)
    {
        final Set<Area> anc = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (Area p = a; p != null; p = p.getParent())
            anc.add(p);
        for (Area p = b; p != null; p = p.getParent())
        {
            if (anc.contains(p))
                return p;
        }
        return null;
    }

    /** The HTML tag name from the area name ({@code <DIV class=...>}), upper case; empty when unknown. */
    private static String tag(Area a)
    {
        final String d = a.getName();
        if (d != null && d.startsWith("<") && d.length() > 1)
        {
            final String inner = d.substring(1).split(">", -1)[0].strip();
            if (inner.isEmpty())
                return "";
            return WS.split(inner)[0].toUpperCase();
        }
        return "";
    }

    private static boolean isBr(Area a)
    {
        final String d = a.getName();
        return d != null && d.startsWith("<BR");
    }

    private static String rstrip(String s)
    {
        return s.stripTrailing();
    }

    private static boolean endsWith(StringBuilder sb, String suffix)
    {
        final int n = sb.length();
        return n >= suffix.length() && sb.substring(n - suffix.length()).equals(suffix);
    }

    private static <T> T last(List<T> list)
    {
        return list.get(list.size() - 1);
    }

}
