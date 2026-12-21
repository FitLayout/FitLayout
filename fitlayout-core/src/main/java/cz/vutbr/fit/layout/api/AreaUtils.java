/**
 * AreaUtils.java
 *
 * Created on 13. 3. 2015, 17:01:42 by burgetr
 */
package cz.vutbr.fit.layout.api;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import cz.vutbr.fit.layout.model.Area;
import cz.vutbr.fit.layout.model.AreaTopology;
import cz.vutbr.fit.layout.model.Box;
import cz.vutbr.fit.layout.model.ContentRect;
import cz.vutbr.fit.layout.model.Rectangular;

/**
 * General purpose area analysis functions.
 * 
 * @author burgetr
 */
public class AreaUtils
{
    
    /**
     * Checks if the given areas are in the same visual group (i.e. "are near each other"). 
     * @param a1
     * @param a2
     * @return
     */
    public static boolean isNeighbor(Area a1, Area a2)
    {
        if (isOnSameLine(a1, a2))
            return true; //on the same line
        else
        {
            //the Y difference is less than half the line height
            int dy = a2.getBounds().getY1() - a1.getBounds().getY2();
            if (dy < 0)
                dy = a1.getBounds().getY1() - a2.getBounds().getY2();
            return dy < a1.getBounds().getHeight() / 2;
        }
    }
    
    /**
     * Checks if the given areas are on the same line.
     * @param a1
     * @param a2
     * @return
     */
    public static boolean isOnSameLine(ContentRect a1, ContentRect a2)
    {
        return isOnSameLine(a1.getBounds(), a2.getBounds());
    }
    
    /**
     * Checks if the given rectangles are on the same line.
     * @param r1
     * @param r2
     * @return
     */
    public static boolean isOnSameLine(Rectangular r1, Rectangular r2)
    {
        Rectangular tall, shrt;
        if (r2.getHeight() > r1.getHeight())
        {
            tall = r2; shrt = r1;
        }
        else
        {
            tall = r1; shrt = r2;
        }
        
        return (tall.getY1() < shrt.midY() && tall.getY2() > shrt.midY());
    }
    
    /**
     * Checks if the given areas are in the same column.
     * @param a1
     * @param a2
     * @return
     */
    public static boolean isInSameColumn(Area a1, Area a2, AreaTopology topology)
    {
        final Rectangular gp1 = topology.getPosition(a1);
        final Rectangular gp2 = topology.getPosition(a2);
        return (gp1.getX1() == gp2.getX1()); 
    }
    
    /**
     * Checks if the given areas are aligned in row or column.
     * @param a1
     * @param a2
     * @return
     */
    public static boolean isAligned(Area a1, Area a2, AreaTopology topology)
    {
        final Rectangular gp1 = topology.getPosition(a1);
        final Rectangular gp2 = topology.getPosition(a2);
        return ((gp1.getX1() == gp2.getX1()) //x-aligned
                || (gp1.getY1() == gp2.getY1())); //y-aligned
    }
    
    /**
     * Checks if the given area has a target URL assigned (it acts as a link)
     * @param a
     * @return
     */
    public static boolean isLink(Area a)
    {
        for (Box box : a.getBoxes())
        {
            if (box.getAttribute("href") != null)
                return true;
        }
        return false;
    }

    /**
     * Scans a list of areas and finds the areas that are befor or after a given area on the same line.
     * @param a the given area
     * @param topology the topology to be used for comparing the area positions
     * @param destBefore the destination collection of areas before the given area
     * @param destAfter the destination collection of areas after the given area
     */
    public static void findAreasBeforeAfter(Area a, AreaTopology topology, List<ContentRect> destBefore, List<ContentRect> destAfter)
    {
        Rectangular gpa = topology.getPosition(a);
        //find before
        int x = gpa.getX1() - 1;
        boolean breakFound = false;
        while (x >= 0 && !breakFound)
        {
            int minX = x;
            for (int y = gpa.getY1(); y <= gpa.getY2(); y++)
            {
                Collection<ContentRect> cands = topology.findAllAreasAt(x, y);
                for (ContentRect cand : cands)
                {
                    if (isOnSameLine(cand, a))
                    {
                        destBefore.add(0, a);
                        Rectangular r = topology.getPosition(cand);
                        minX = Math.min(minX, r.getX1()); 
                    }
                    else
                        breakFound = true; // found some area breaking the line
                }
            }
            x = minX - 1; 
        }
        //find after
        x = gpa.getX2() + 1;
        breakFound = false;
        while (x < topology.getTopologyWidth() && !breakFound)
        {
            int maxX = x;
            for (int y = gpa.getY1(); y <= gpa.getY2(); y++)
            {
                Collection<ContentRect> cands = topology.findAllAreasAt(x, y);
                for (ContentRect cand : cands)
                {
                    if (isOnSameLine(cand, a))
                    {
                        destAfter.add(a);
                        Rectangular r = topology.getPosition(cand);
                        maxX = Math.max(maxX, r.getX2());
                    }
                    else
                        breakFound = true; // found some area breaking the line
                }
            }
            x = maxX + 1; 
        }
    }
    
    public static void findAreasBelow(Area a, AreaTopology topology, List<ContentRect> destBelow)
    {
        Rectangular gpa = topology.getPosition(a);
        
        int y = gpa.getY2() + 1;
        boolean found = false;
        while (y < topology.getTopologyHeight() && !found)
        {
            int x = gpa.getX1();
            while (x <= gpa.getX2())
            {
                int maxX = x;
                Collection<ContentRect> cands = topology.findAllAreasAt(x, y);
                if (!cands.isEmpty())
                {
                    for (ContentRect cand : cands)
                    {
                        destBelow.add(cand);
                        Rectangular r = topology.getPosition(cand);
                        maxX = Math.max(maxX, r.getX2());
                    }
                    found = true;
                }
                x = maxX + 1;
            }
            y++;
        }
    }
    
    /**
     * Checks if a given area overlaps with any other area contained in a given collection
     * @param a the area 
     * @param col the collection of other areas for checking overlaps
     * @return true if the area a overlaps with any area from col
     */
    public static boolean intersectsWithAny(Area a, Collection<Area> col)
    {
        for (Area b : col)
        {
            if (a.getBounds().intersects(b.getBounds()))
                return true;
        }
        return false;
    }
    
    /**
     * Tests two collections of areas for overlaps.
     * @param areas1 the first area collection
     * @param areas2 the second area collection
     * @param minPercentage the minimal percentage of the areas to be shared to say that the areas overlap
     * @return {@code true} when some area from areas1 overlaps any area from areas2
     */
    public static boolean areasOverlap(Collection<Area> areas1, Collection<Area> areas2, double minPercentage)
    {
        for (Area a1 : areas1)
        {
            for (Area a2 : areas2)
            {
                if (areasOverlap(a1, a2, minPercentage))
                    return true;
            }
        }
        return false;
    }
 
    /**
     * Tests a collection of areas for overlaps with another area
     * @param a1 the area
     * @param areas2 the area collection
     * @param minPercentage the minimal percentage of the areas to be shared to say that the areas overlap
     * @return {@code true} when some area from areas2 overlaps a1
     */
    public static boolean areasOverlap(Area a1, Collection<Area> areas2, double minPercentage)
    {
        for (Area a2 : areas2)
        {
            if (areasOverlap(a1, a2, minPercentage))
                return true;
        }
        return false;
    }
    
    /**
     * Tests whether an area overlaps with another area
     * @param a1 the first area
     * @param a2 the second area
     * @param minPercentage the minimal percentage of the areas to be shared to say that the areas overlap
     * @return {@code true} when a2 overlaps a1
     */
    public static boolean areasOverlap(Area a1, Area a2, double minPercentage)
    {
        final Rectangular intr = a1.getBounds().intersection(a2.getBounds());
        if (!intr.isEmpty())
        {
            final int shared = intr.getArea();
            final double sp1 = (double) shared / a1.getBounds().getArea();
            final double sp2 = (double) shared / a2.getBounds().getArea();
            return (sp1 >= minPercentage || sp2 >= minPercentage);
        }
        else
            return false;
    }

    /**
     * Creates a list content rectangles from the child areas of a given area. 
     * @param parent the parent area
     * @return the list of its child areas
     */
    public static List<ContentRect> getChildrenAsContentRects(Area parent)
    {
        final List<ContentRect> children = new ArrayList<>(parent.getChildCount());
        children.addAll(parent.getChildren());
        return children;
    }
    
    /**
     * Finds the dominant box of an area: the box with the longest text among the boxes contained
     * directly in the area ({@link Area#getBoxes()}); the first one in the document order
     * when several boxes have the same text length. Only text boxes count for the text length
     * (the same text as stored in {@code box:text}). The dominant box represents the style properties
     * that are only available on boxes (color, font family, HTML tag name).
     * @param area the area to examine
     * @return the dominant box or {@code null} when the area contains no boxes
     */
    public static Box getDominantBox(Area area)
    {
        Box best = null;
        int bestLen = -1;
        for (Box box : area.getBoxes())
        {
            final int len = textLength(box);
            if (best == null || len > bestLen || (len == bestLen && box.getOrder() < best.getOrder()))
            {
                best = box;
                bestLen = len;
            }
        }
        return best;
    }

    private static int textLength(Box box)
    {
        if (box.getType() == Box.Type.TEXT_CONTENT)
        {
            final String text = box.getText();
            return (text == null) ? 0 : text.length();
        }
        else
            return 0;
    }

    public static float statRound(float value)
    {
        final float f = 100000f;
        return Math.round(value * f) / f;
    }

}
