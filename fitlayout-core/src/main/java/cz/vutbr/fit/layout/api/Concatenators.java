/**
 * Concatenators.java
 *
 * Created on 26. 9. 2022, 9:46:40 by burgetr
 */
package cz.vutbr.fit.layout.api;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import cz.vutbr.fit.layout.model.Area;
import cz.vutbr.fit.layout.model.Box;
import cz.vutbr.fit.layout.model.Rectangular;

/**
 * Pre-defined common concatenators for joining sequences of boxes and areas.
 * 
 * @author burgetr
 */
public class Concatenators
{
    private static BoxConcatenator defaultBoxConcatenator = new SeparatedBoxConcatenator(" ");
    private static AreaConcatenator defaultAreaConcatenator = new PlainAreaConcatenator(defaultBoxConcatenator);
    
    /**
     * The default box concatenator that concatenates the text content of boxes separated
     * by spaces.
     * @return The box concatenator instance.
     */
    public static BoxConcatenator getDefaultBoxConcatenator()
    {
        return defaultBoxConcatenator;
    }

    /**
     * The default area concatenator that concatenates the area contents with no separators
     * and boxes with the default (space-separated) concatenator.
     * @return The area concatenator instance.
     */
    public static AreaConcatenator getDefaultAreaConcatenator()
    {
        return defaultAreaConcatenator;
    }

    /**
     * A box concatenator that simply concatenates the box text without any
     * separators.
     * 
     * @author burgetr
     */
    public static class PlainBoxConcatenator implements BoxConcatenator
    {
        @Override
        public String concat(List<Box> elems)
        {
            return elems
                    .stream()
                    .map(b -> b.getText(this))
                    .collect(Collectors.joining());
        }
    }

    /**
     * A box concatenator that concatenates the box text using a given
     * separator.
     * 
     * @author burgetr
     */
    public static class SeparatedBoxConcatenator implements BoxConcatenator
    {
        private String separator;

        public SeparatedBoxConcatenator(String separator)
        {
            this.separator = separator;
        }

        @Override
        public String concat(List<Box> elems)
        {
            return elems
                    .stream()
                    .map(b -> b.getText(this))
                    .collect(Collectors.joining(separator));
        }
    }

    /**
     * An area concatenator that simply concatenates the area text contents without any
     * separators.
     * 
     * @author burgetr
     */
    public static class PlainAreaConcatenator implements AreaConcatenator
    {
        private BoxConcatenator boxConcatenator;
        
        public PlainAreaConcatenator(BoxConcatenator boxConcatenator)
        {
            this.boxConcatenator = boxConcatenator;
        }

        @Override
        public String concat(List<Area> elems)
        {
            return elems
                    .stream()
                    .map(a -> a.getText(this))
                    .collect(Collectors.joining());
        }

        @Override
        public BoxConcatenator getBoxConcatenator()
        {
            return boxConcatenator;
        }
    }

    /**
     * An area concatenator that concatenates the area text using a given
     * separator.
     * 
     * @author burgetr
     */
    public static class SeparatedAreaConcatenator implements AreaConcatenator
    {
        private String separator;
        private BoxConcatenator boxConcatenator;

        public SeparatedAreaConcatenator(String separator, BoxConcatenator boxConcatenator)
        {
            this.separator = separator;
            this.boxConcatenator = boxConcatenator;
        }

        @Override
        public String concat(List<Area> elems)
        {
            return elems
                    .stream()
                    .map(b -> b.getText(this))
                    .collect(Collectors.joining(separator));
        }
        
        @Override
        public BoxConcatenator getBoxConcatenator()
        {
            return boxConcatenator;
        }
    }

    /**
     * A box concatenator that inserts a separator between two text boxes only where the page
     * shows a space or a break between them (unlike {@link SeparatedBoxConcatenator}, which
     * joins "<b>Adil</b>, Dr" as "Adil , Dr"). The text boxes (the leaves of the box subtrees,
     * in their order) are joined with the separator when
     * <ul>
     * <li>they lie on different lines (vertical overlap below a half of the lower box),</li>
     * <li>their nearest non-inline ancestor boxes differ (e.g. two table cells or list items),</li>
     * <li>a whitespace-only text box lies between them, or</li>
     * <li>the horizontal gap between them is at least {@code gapThreshold} times the font size;</li>
     * </ul>
     * otherwise they are joined directly. No separator is added where one of the texts already
     * ends / starts with whitespace (the whitespace is kept).
     * 
     * @author burgetr
     */
    public static class LayoutBoxConcatenator implements BoxConcatenator
    {
        /** The default gap threshold (fraction of the font size). */
        public static final float DEFAULT_GAP_THRESHOLD = 0.15f;
        
        private String separator;
        private float gapThreshold;

        public LayoutBoxConcatenator()
        {
            this(" ", DEFAULT_GAP_THRESHOLD);
        }
        
        public LayoutBoxConcatenator(String separator, float gapThreshold)
        {
            this.separator = separator;
            this.gapThreshold = gapThreshold;
        }

        public String getSeparator()
        {
            return separator;
        }

        public float getGapThreshold()
        {
            return gapThreshold;
        }

        @Override
        public String concat(List<Box> elems)
        {
            final List<Box> texts = new ArrayList<>();
            for (Box box : elems)
                collectTextBoxes(box, texts);
            return join(texts);
        }
        
        /**
         * Joins a sequence of text boxes.
         * @param texts the text boxes (leaf boxes) in their order
         * @return the resulting text
         */
        public String join(List<Box> texts)
        {
            final StringBuilder ret = new StringBuilder();
            Box prev = null;
            boolean pendingSpace = false;
            for (Box box : texts)
            {
                final String text = box.getOwnText();
                if (text == null || text.isEmpty())
                    continue;
                if (text.isBlank())
                {
                    pendingSpace = true;
                    continue;
                }
                if (prev != null && !endsWithSpace(ret) && !Character.isWhitespace(text.charAt(0))
                        && (pendingSpace || isSeparated(prev, box)))
                    ret.append(separator);
                ret.append(text);
                prev = box;
                pendingSpace = false;
            }
            return ret.toString();
        }
        
        /**
         * Decides whether two consecutive text boxes are visually separated.
         * @param b1 the first box
         * @param b2 the following box
         * @return {@code true} when a separator should be inserted between them
         */
        public boolean isSeparated(Box b1, Box b2)
        {
            final Rectangular r1 = b1.getBounds();
            final Rectangular r2 = b2.getBounds();
            final int overlap = Math.min(r1.getY2(), r2.getY2()) - Math.max(r1.getY1(), r2.getY1()) + 1;
            if (overlap * 2 < Math.min(r1.getHeight(), r2.getHeight()))
                return true; // different lines
            if (blockAncestor(b1) != blockAncestor(b2))
                return true; // different block-level containers (cells, list items, ...)
            float fs = Math.min(b1.getTextStyle().getFontSize(), b2.getTextStyle().getFontSize());
            if (fs <= 0)
                fs = Math.max(b1.getTextStyle().getFontSize(), b2.getTextStyle().getFontSize());
            final int gap = r2.getX1() - r1.getX2() - 1;
            return fs > 0 && gap >= gapThreshold * fs;
        }
        
        private static boolean endsWithSpace(StringBuilder sb)
        {
            return sb.length() > 0 && Character.isWhitespace(sb.charAt(sb.length() - 1));
        }
        
        private static Box blockAncestor(Box box)
        {
            Box cur = box.getParent();
            while (cur != null && (cur.getDisplayType() == null || cur.getDisplayType() == Box.DisplayType.INLINE))
                cur = cur.getParent();
            return cur;
        }
        
        /**
         * Collects the leaf boxes of a box subtree in their order.
         */
        public static void collectTextBoxes(Box root, List<Box> dest)
        {
            if (root.isLeaf())
                dest.add(root);
            else
                for (Box child : root.getChildren())
                    collectTextBoxes(child, dest);
        }
    }

    /**
     * An area concatenator that joins the text boxes of all the areas with a {@link LayoutBoxConcatenator}:
     * the separator is inserted only where the page shows a space or a break, both between the boxes
     * of a single area and between areas.
     * 
     * @author burgetr
     */
    public static class LayoutAreaConcatenator implements AreaConcatenator
    {
        private LayoutBoxConcatenator boxConcatenator;
        
        public LayoutAreaConcatenator(LayoutBoxConcatenator boxConcatenator)
        {
            this.boxConcatenator = boxConcatenator;
        }

        @Override
        public String concat(List<Area> elems)
        {
            final List<Box> texts = new ArrayList<>();
            for (Area area : elems)
                collectTextBoxes(area, texts);
            return boxConcatenator.join(texts);
        }

        @Override
        public BoxConcatenator getBoxConcatenator()
        {
            return boxConcatenator;
        }
        
        private static void collectTextBoxes(Area root, List<Box> dest)
        {
            if (root.isLeaf())
            {
                for (Box box : root.getBoxes())
                    LayoutBoxConcatenator.collectTextBoxes(box, dest);
            }
            else
                for (Area child : root.getChildren())
                    collectTextBoxes(child, dest);
        }
    }

}
