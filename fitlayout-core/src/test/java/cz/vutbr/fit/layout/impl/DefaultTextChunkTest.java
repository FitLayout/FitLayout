/**
 * DefaultTextChunkTest.java
 */
package cz.vutbr.fit.layout.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import cz.vutbr.fit.layout.model.Box;
import cz.vutbr.fit.layout.model.Color;
import cz.vutbr.fit.layout.model.Rectangular;

/**
 * Tests for the {@link DefaultTextChunk} construction from a source area.
 */
public class DefaultTextChunkTest
{

    private static DefaultBox box(int order, String text, Color color, String font)
    {
        DefaultBox box = new DefaultBox();
        box.setOrder(order);
        box.setType(Box.Type.TEXT_CONTENT);
        box.setOwnText(text);
        box.setColor(color);
        box.setFontFamily(font);
        box.setBounds(new Rectangular(0, 0, 10, 10));
        box.setVisualBounds(new Rectangular(0, 0, 10, 10));
        return box;
    }

    @Test
    public void styleFromDominantBox()
    {
        DefaultArea area = new DefaultArea(new Rectangular(0, 0, 100, 10));
        area.addBox(box(1, ", ", new Color(255, 0, 0), "Serif"));
        Box main = box(2, "Dr Mahum", new Color(0, 0, 255), "Sans");
        area.addBox(main);
        DefaultTextChunk chunk = new DefaultTextChunk(area.getBounds(), area);
        assertSame(main, chunk.getSourceBox());
        assertSame(area, chunk.getSourceArea());
        assertEquals(new Color(0, 0, 255), chunk.getColor());
        assertEquals("Sans", chunk.getFontFamily());
    }

    @Test
    public void noBoxes()
    {
        DefaultArea area = new DefaultArea(new Rectangular(0, 0, 100, 10));
        DefaultTextChunk chunk = new DefaultTextChunk(area.getBounds(), area);
        assertNull(chunk.getSourceBox());
        assertEquals(Color.BLACK, chunk.getColor());
        assertEquals("", chunk.getFontFamily());
    }

}
