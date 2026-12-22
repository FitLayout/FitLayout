/**
 * TextBlocksSourceTest.java
 */
package cz.vutbr.fit.layout.text.chunks;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import cz.vutbr.fit.layout.api.Concatenators;
import cz.vutbr.fit.layout.impl.DefaultArea;
import cz.vutbr.fit.layout.impl.DefaultBox;
import cz.vutbr.fit.layout.model.Area;
import cz.vutbr.fit.layout.model.Box;
import cz.vutbr.fit.layout.model.Color;
import cz.vutbr.fit.layout.model.Rectangular;
import cz.vutbr.fit.layout.model.TextChunk;
import cz.vutbr.fit.layout.model.TextStyle;

/**
 * Tests for {@link TextBlocksSource} (the same cases as ontomatch tests/test_textblocks.py).
 */
public class TextBlocksSourceTest
{
    private static final Color BLACK = new Color(0, 0, 0);

    /** a leaf area of height 24 with one text box */
    private static DefaultArea leaf(String text, int x, int y, int w, float fw, Color color)
    {
        final Rectangular r = new Rectangular(x, y, x + w - 1, y + 23);
        DefaultArea area = new DefaultArea(r);
        if (!text.isEmpty())
        {
            DefaultBox box = new DefaultBox();
            box.setType(Box.Type.TEXT_CONTENT);
            box.setOwnText(text);
            box.setColor(color);
            box.setBounds(r);
            box.setVisualBounds(r);
            TextStyle st = new TextStyle();
            st.setFontSizeSum(20f * text.length());
            st.setFontWeightSum(fw * text.length());
            st.setContentLength(text.length());
            box.setTextStyle(st);
            area.addBox(box);
        }
        return area;
    }

    private static DefaultArea leaf(String text, int x, int y, int w)
    {
        return leaf(text, x, y, w, 1.0f, BLACK);
    }

    /** a container at x=100 of the given width with the given children */
    private static DefaultArea page(int width, Area... children)
    {
        DefaultArea root = new DefaultArea(new Rectangular(100, 100, 100 + width - 1, 499));
        for (Area c : children)
            root.appendChild(c);
        return root;
    }

    private static List<String> texts(Area root)
    {
        final List<String> ret = new ArrayList<>();
        for (TextChunk c : new TextBlocksSource(root, Concatenators.getDefaultAreaConcatenator()).getTextChunks())
            ret.add(c.getText());
        return ret;
    }

    @Test
    public void wrappedNameIsOneBlock()
    {
        DefaultArea l0 = leaf("Michalis", 100, 100, 74);
        DefaultArea l1 = leaf("Kokologiannakis", 100, 130, 147);
        Area root = page(168, l0, l1, leaf("Assistant Professor", 100, 160, 150, 0f, BLACK));
        List<TextChunk> chunks = new TextBlocksSource(root, Concatenators.getDefaultAreaConcatenator()).getTextChunks();
        assertEquals("Michalis Kokologiannakis", chunks.get(0).getText());
        assertEquals(List.of(l0, l1), chunks.get(0).getSourceAreas());
        assertEquals(new Rectangular(100, 100, 246, 153), chunks.get(0).getBounds());
        assertEquals("Assistant Professor", chunks.get(1).getText());
        assertEquals(2, chunks.size());
    }

    @Test
    public void stackedListItemsAreNotMerged()
    {
        Area root = page(600, leaf("Kolář Dušan", 100, 100, 120), leaf("Meduna Alexandr", 100, 128, 160),
                leaf("Bílková Michaela", 100, 156, 150));
        assertEquals(List.of("Kolář Dušan", "Meduna Alexandr", "Bílková Michaela"), texts(root));
    }

    @Test
    public void hyphenGlueAndStyleBreak()
    {
        Area root = page(150, leaf("Celestine Mendler-", 100, 100, 145), leaf("Dünner", 100, 128, 60),
                leaf("Associate", 100, 156, 90, 1.0f, new Color(0x55, 0x55, 0x55)));
        assertEquals(List.of("Celestine Mendler-Dünner", "Associate"), texts(root));
    }

    @Test
    public void brEndsTheBlock()
    {
        DefaultArea br = leaf("", 238, 100, 2);
        br.setName("<BR>");
        Area root = page(140, leaf("Assistant Professor", 100, 100, 138), br, leaf("Member, Ken", 100, 128, 97),
                leaf("Kennedy Institute", 100, 156, 130));
        assertEquals(List.of("Assistant Professor", "Member, Ken Kennedy Institute"), texts(root));
    }

    @Test
    public void brAfterCommaContinues()
    {
        DefaultArea br = leaf("", 238, 100, 2);
        br.setName("<BR>");
        Area root = page(140, leaf("Assistant Professor,", 100, 100, 138), br, leaf("Teaching Stream", 100, 128, 110));
        assertEquals(List.of("Assistant Professor, Teaching Stream"), texts(root));
    }

    @Test
    public void joinLines()
    {
        assertEquals("a - b", TextBlocksSource.joinLines(List.of("a -", "b")));
        assertEquals("Human-Computer", TextBlocksSource.joinLines(List.of("Human-", "Computer")));
    }

    @Test
    public void siblingBlockElementsAreNotWrapped()
    {
        DefaultArea d0 = new DefaultArea(new Rectangular(100, 100, 395, 123));
        d0.setName("<DIV>");
        d0.appendChild(leaf("Annenberg School for Communication", 100, 100, 296));
        DefaultArea d1 = new DefaultArea(new Rectangular(100, 128, 217, 151));
        d1.setName("<DIV>");
        d1.appendChild(leaf("Bioengineering", 100, 128, 118));
        Area root = page(335, d0, d1);
        assertEquals(List.of("Annenberg School for Communication", "Bioengineering"), texts(root));
    }

}
