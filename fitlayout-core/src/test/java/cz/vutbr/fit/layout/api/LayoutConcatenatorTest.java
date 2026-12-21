/**
 * LayoutConcatenatorTest.java
 */
package cz.vutbr.fit.layout.api;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import cz.vutbr.fit.layout.impl.DefaultArea;
import cz.vutbr.fit.layout.impl.DefaultBox;
import cz.vutbr.fit.layout.model.Box;
import cz.vutbr.fit.layout.model.Rectangular;
import cz.vutbr.fit.layout.model.TextStyle;

/**
 * Tests for {@link Concatenators.LayoutBoxConcatenator} and {@link Concatenators.LayoutAreaConcatenator}.
 */
public class LayoutConcatenatorTest
{
    private static final float FS = 20f;

    private static DefaultBox element(Box.DisplayType type, int x1, int y1, int x2, int y2)
    {
        DefaultBox box = new DefaultBox();
        box.setType(Box.Type.ELEMENT);
        box.setDisplayType(type);
        box.setBounds(new Rectangular(x1, y1, x2, y2));
        box.setVisualBounds(new Rectangular(x1, y1, x2, y2));
        return box;
    }

    /** a text box in a given parent; one character = 10 px, line height 20 px */
    private static DefaultBox text(DefaultBox parent, String text, int x1, int y1)
    {
        DefaultBox box = new DefaultBox();
        box.setType(Box.Type.TEXT_CONTENT);
        box.setOwnText(text);
        final Rectangular r = new Rectangular(x1, y1, x1 + 10 * text.length() - 1, y1 + 19);
        box.setBounds(r);
        box.setVisualBounds(r);
        TextStyle style = new TextStyle();
        style.setFontSizeSum(FS * text.length());
        style.setContentLength(text.length());
        box.setTextStyle(style);
        parent.appendChild(box);
        return box;
    }

    private static DefaultArea area(Box... boxes)
    {
        DefaultArea area = new DefaultArea(new Rectangular(0, 0, 1000, 100));
        for (Box b : boxes)
            area.addBox(b);
        return area;
    }

    private static DefaultArea parent(DefaultArea... children)
    {
        DefaultArea area = new DefaultArea(new Rectangular(0, 0, 1000, 100));
        for (DefaultArea c : children)
            area.appendChild(c);
        return area;
    }

    private static final Concatenators.LayoutAreaConcatenator LAYOUT =
            new Concatenators.LayoutAreaConcatenator(new Concatenators.LayoutBoxConcatenator());

    @Test
    public void adjacentInlineBoxesAreGlued()
    {
        // <div><b>Adil</b>, Dr Mahum</div>
        DefaultBox div = element(Box.DisplayType.BLOCK, 0, 0, 999, 19);
        DefaultBox b = element(Box.DisplayType.INLINE, 0, 0, 39, 19);
        div.appendChild(b);
        DefaultBox t1 = text(b, "Adil", 0, 0);
        DefaultBox t2 = text(div, ", Dr Mahum", 40, 0);
        DefaultArea root = parent(area(t1), area(t2));
        assertEquals("Adil , Dr Mahum", root.getText(" "));
        assertEquals("Adil, Dr Mahum", root.getText(LAYOUT));
    }

    @Test
    public void gapWhitespaceAndLines()
    {
        DefaultBox div = element(Box.DisplayType.BLOCK, 0, 0, 999, 59);
        DefaultBox t1 = text(div, "prof.", 0, 0);
        DefaultBox t2 = text(div, "Milan", 55, 0);       // gap 5 px >= 0.15 * 20
        DefaultBox t3 = text(div, "Hladik ", 110, 0);    // ends with a space
        DefaultBox t4 = text(div, "Ph.D.", 180, 0);
        DefaultBox t5 = text(div, "next", 0, 20);        // next line
        DefaultBox t6 = text(div, "line", 40, 20);       // adjacent
        assertEquals("prof. Milan Hladik Ph.D. nextline", area(t1, t2, t3, t4, t5, t6).getText(LAYOUT));
        assertEquals("prof.MilanHladik Ph.D. nextline",     // 5 px gaps < 0.3 * 20
                new Concatenators.LayoutBoxConcatenator(" ", 0.3f).concat(java.util.List.of(t1, t2, t3, t4, t5, t6)));
    }

    @Test
    public void blockBoundariesAndBlankBoxes()
    {
        // two adjacent table cells, then a blank text box between inline texts
        DefaultBox row = element(Box.DisplayType.TABLE_ROW, 0, 0, 999, 19);
        DefaultBox c1 = element(Box.DisplayType.TABLE_CELL, 0, 0, 49, 19);
        DefaultBox c2 = element(Box.DisplayType.TABLE_CELL, 50, 0, 99, 19);
        row.appendChild(c1);
        row.appendChild(c2);
        DefaultBox t1 = text(c1, "Rooms", 0, 0);
        DefaultBox t2 = text(c2, "S325", 50, 0);
        DefaultBox span = element(Box.DisplayType.INLINE, 90, 0, 999, 19);
        c2.appendChild(span);
        DefaultBox t3 = text(span, " ", 90, 0);
        DefaultBox t4 = text(span, "N212", 90, 0);
        assertEquals("Rooms S325 N212", area(t1, t2, t3, t4).getText(LAYOUT));
        assertEquals("Rooms|S325|N212",
                new Concatenators.LayoutBoxConcatenator("|", 0.15f).concat(java.util.List.of(t1, t2, t3, t4)));
    }

    @Test
    public void elementBoxesAreExpanded()
    {
        // a leaf area holding the element box: its text leaves are joined
        DefaultBox p = element(Box.DisplayType.BLOCK, 0, 0, 999, 19);
        DefaultBox a = element(Box.DisplayType.INLINE, 0, 0, 59, 19);
        p.appendChild(a);
        text(a, "Email", 0, 0);
        text(p, ":", 50, 0);
        text(p, "x@y.cz", 70, 0);
        assertEquals("Email: x@y.cz", area(p).getText(LAYOUT));
    }

}
