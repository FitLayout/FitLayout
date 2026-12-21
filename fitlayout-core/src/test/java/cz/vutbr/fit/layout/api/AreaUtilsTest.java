/**
 * AreaUtilsTest.java
 */
package cz.vutbr.fit.layout.api;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import cz.vutbr.fit.layout.impl.DefaultArea;
import cz.vutbr.fit.layout.impl.DefaultBox;
import cz.vutbr.fit.layout.model.Box;
import cz.vutbr.fit.layout.model.Rectangular;

/**
 * Tests for {@link AreaUtils}.
 */
public class AreaUtilsTest
{

    private static DefaultBox box(int order, Box.Type type, String text)
    {
        DefaultBox box = new DefaultBox();
        box.setOrder(order);
        box.setType(type);
        box.setOwnText(text);
        box.setBounds(new Rectangular(0, 0, 10, 10));
        box.setVisualBounds(new Rectangular(0, 0, 10, 10));
        return box;
    }

    @Test
    public void dominantBoxLongestText()
    {
        DefaultArea area = new DefaultArea(new Rectangular(0, 0, 100, 10));
        Box b1 = box(1, Box.Type.TEXT_CONTENT, ", ");
        Box b2 = box(2, Box.Type.TEXT_CONTENT, "Adil");
        Box b3 = box(3, Box.Type.TEXT_CONTENT, "Dr Mahum");
        area.addBox(b1);
        area.addBox(b2);
        area.addBox(b3);
        assertSame(b3, AreaUtils.getDominantBox(area));
    }

    @Test
    public void dominantBoxTieAndNonText()
    {
        DefaultArea area = new DefaultArea(new Rectangular(0, 0, 100, 10));
        Box elem = box(1, Box.Type.ELEMENT, "ignored element text");
        Box later = box(5, Box.Type.TEXT_CONTENT, "abc");
        Box earlier = box(3, Box.Type.TEXT_CONTENT, "xyz");
        area.addBox(elem);
        area.addBox(later);
        area.addBox(earlier);
        assertSame(earlier, AreaUtils.getDominantBox(area));
    }

    @Test
    public void dominantBoxNoText()
    {
        DefaultArea area = new DefaultArea(new Rectangular(0, 0, 100, 10));
        assertNull(AreaUtils.getDominantBox(area));
        Box e1 = box(4, Box.Type.ELEMENT, "");
        Box e2 = box(2, Box.Type.REPLACED_CONTENT, "");
        area.addBox(e1);
        area.addBox(e2);
        assertSame(e2, AreaUtils.getDominantBox(area));
    }

}
