/**
 * RelationAnalyzerTextLinesTest.java
 */
package cz.vutbr.fit.layout.patterns;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.Test;

import cz.vutbr.fit.layout.impl.DefaultTextChunk;
import cz.vutbr.fit.layout.model.AreaConnection;
import cz.vutbr.fit.layout.model.Rectangular;
import cz.vutbr.fit.layout.model.Relation;
import cz.vutbr.fit.layout.model.TextStyle;

/**
 * Tests for {@link RelationAnalyzerTextLines}.
 */
public class RelationAnalyzerTextLinesTest
{
    private static int ids = 0;

    /** a chunk with the bounds x, y, w, h and the font size 10 */
    private static DefaultTextChunk chunk(String name, int x, int y, int w, int h)
    {
        DefaultTextChunk c = new DefaultTextChunk();
        c.setId(ids++);
        c.setName(name);
        c.setText(name);
        c.setBounds(new Rectangular(x, y, x + w - 1, y + h - 1));
        TextStyle st = new TextStyle();
        st.setFontSizeSum(10f);
        st.setContentLength(1);
        c.setTextStyle(st);
        return c;
    }

    private static String rels(Rectangular a, Rectangular b)
    {
        StringBuilder sb = new StringBuilder();
        for (Relation r : RelationAnalyzerTextLines.relations(a, 10f, b, 10f))
            sb.append(sb.length() > 0 ? " " : "").append(r.getName());
        return sb.toString();
    }

    @Test
    public void sameLine()
    {
        Rectangular label = new Rectangular(0, 0, 49, 19);     // x 0..49
        assertEquals("sameLine after onRight", rels(label, new Rectangular(50, 0, 99, 19)));   // touching
        assertEquals("sameLine after onRight", rels(label, new Rectangular(75, 5, 99, 24)));   // gap 25 = 2.5 f
        assertEquals("sameLine after", rels(label, new Rectangular(76, 0, 99, 19)));           // gap 26
        assertEquals("sameLine", rels(new Rectangular(50, 0, 99, 19), label));                  // before
        assertEquals("", rels(label, new Rectangular(60, 11, 99, 30)));                         // overlap 9 < 10
    }

    @Test
    public void below()
    {
        Rectangular a = new Rectangular(0, 0, 49, 19);
        assertEquals("lineBelow below", rels(a, new Rectangular(10, 20, 59, 39)));      // gap 0
        assertEquals("lineBelow below", rels(a, new Rectangular(10, 32, 59, 51)));      // gap 12 = 1.2 f
        assertEquals("", rels(a, new Rectangular(10, 33, 59, 52)));                     // gap 13
        assertEquals("lineBelow", rels(a, new Rectangular(50, 20, 99, 39)));            // no x-overlap
        assertEquals("lineBelow below", rels(a, new Rectangular(0, 18, 49, 37)));       // 2 px tolerance (overlap 2 < 10)
        assertEquals("", rels(new Rectangular(10, 20, 59, 39), a));                     // above
    }

    @Test
    public void connectionsReadBRelA()
    {
        DefaultTextChunk name = chunk("name", 0, 0, 50, 20);
        DefaultTextChunk phone = chunk("phone", 60, 0, 50, 20);
        DefaultTextChunk title = chunk("title", 0, 22, 80, 20);
        RelationAnalyzerTextLines ra = new RelationAnalyzerTextLines(List.of(name, phone, title));
        ra.extractConnections();
        Set<String> got = new TreeSet<>();
        for (AreaConnection c : ra.getConnections())
        {
            assertEquals(1.0f, c.getWeight(), 0f);
            got.add(((DefaultTextChunk) c.getA1()).getName() + " " + c.getRelation().getName() + " "
                    + ((DefaultTextChunk) c.getA2()).getName());
        }
        assertEquals(new TreeSet<>(List.of(
                "phone sameLine name", "name sameLine phone", "phone after name", "phone onRight name",
                "title lineBelow name", "title below name", "title lineBelow phone", "title below phone")), got);
    }
}
