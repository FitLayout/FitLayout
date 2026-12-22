/**
 * RelationAnalyzerTextLines.java
 *
 * Created on 22. 12. 2026 by burgetr
 */
package cz.vutbr.fit.layout.patterns;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import cz.vutbr.fit.layout.model.AreaConnection;
import cz.vutbr.fit.layout.model.ContentRect;
import cz.vutbr.fit.layout.model.Rectangular;
import cz.vutbr.fit.layout.model.Relation;

/**
 * Boolean spatial relations between text on the same line or on the next line, with the gaps measured in font
 * sizes (method {@code textLines}). They are the relations used for the mapping search of the WEBIST 2019 paper
 * (Burget: "Model-based Extraction of Structured Data from Web Pages"), with the thresholds of the ontology-matching
 * project ({@code mapping/relations.py}). For an ordered pair of rectangles
 * {@code a}, {@code b} (f = the larger font size of the two):
 * <ul>
 * <li>{@code b sameLine a}: the y-projections overlap by at least 50 % of the smaller height (both directions);</li>
 * <li>{@code b after a}: on the same line, b starts at or right of the end of a;</li>
 * <li>{@code b onRight a}: after, with the horizontal gap at most {@link #ONRIGHT_GAP}·f;</li>
 * <li>{@code b lineBelow a}: not on the same line, b starts below a (2 px tolerance) with the vertical gap at most
 * {@link #BELOW_GAP}·f, anywhere horizontally;</li>
 * <li>{@code b below a}: lineBelow and the x-projections overlap.</li>
 * </ul>
 * The relations are boolean: every connection has the weight 1. Following the FitLayout convention, the connection
 * {@code (b, a, rel)} reads "b is rel of a" (e.g. b is below a); the inverse relations are not added.
 *
 * @author burgetr
 */
public class RelationAnalyzerTextLines implements RelationAnalyzer
{
    /** The maximal horizontal gap of onRight in font sizes (the WEBIST "connected line" gap). */
    public static final float ONRIGHT_GAP = 2.5f;
    /** The maximal vertical gap of below / lineBelow in font sizes. */
    public static final float BELOW_GAP = 1.2f;

    private static final List<Relation> ANALYZED_RELATIONS =
            List.of(Relations.ONRIGHT, Relations.AFTER, Relations.SAMELINE, Relations.BELOW, Relations.LINEBELOW);

    private final List<ContentRect> rects;
    private final Set<AreaConnection> connections;

    public RelationAnalyzerTextLines(Collection<? extends ContentRect> rects)
    {
        this.rects = new ArrayList<>(rects);
        this.connections = new HashSet<>();
    }

    @Override
    public List<Relation> getAnalyzedRelations()
    {
        return ANALYZED_RELATIONS;
    }

    @Override
    public void extractConnections()
    {
        connections.clear();
        for (ContentRect a : rects)
        {
            for (ContentRect b : rects)
            {
                if (a != b)
                {
                    for (Relation rel : relations(a.getBounds(), fontSize(a), b.getBounds(), fontSize(b)))
                        connections.add(new AreaConnection(b, a, rel, 1.0f));
                }
            }
        }
    }

    @Override
    public Set<AreaConnection> getConnections()
    {
        return connections;
    }

    /**
     * The relations that hold for b with respect to a ("b is rel of a").
     * @param a the bounds of the first rectangle
     * @param fsa its font size
     * @param b the bounds of the second rectangle
     * @param fsb its font size
     * @return the list of relations
     */
    public static List<Relation> relations(Rectangular a, float fsa, Rectangular b, float fsb)
    {
        final List<Relation> ret = new ArrayList<>(3);
        final float fs = Math.max(fsa, fsb);
        if (sameLine(a, b))
        {
            ret.add(Relations.SAMELINE);
            if (b.getX1() >= a.getX2())
            {
                ret.add(Relations.AFTER);
                if (b.getX1() - (a.getX2() + 1) <= ONRIGHT_GAP * fs)
                    ret.add(Relations.ONRIGHT);
            }
        }
        else
        {
            final int gap = b.getY1() - (a.getY2() + 1);
            if (gap >= -2 && gap <= BELOW_GAP * fs)
            {
                ret.add(Relations.LINEBELOW);
                if (overlap(a.getX1(), a.getX2(), b.getX1(), b.getX2()) > 0)
                    ret.add(Relations.BELOW);
            }
        }
        return ret;
    }

    /**
     * Same line: the y-projections overlap by at least a half of the smaller height.
     */
    public static boolean sameLine(Rectangular a, Rectangular b)
    {
        final int m = Math.min(a.getHeight(), b.getHeight());
        return m > 0 && overlap(a.getY1(), a.getY2(), b.getY1(), b.getY2()) / (float) m >= 0.5f;
    }

    /** The length of the overlap of two closed pixel intervals. */
    private static int overlap(int a1, int a2, int b1, int b2)
    {
        return Math.max(0, Math.min(a2, b2) + 1 - Math.max(a1, b1));
    }

    /** The font size of a rectangle, 1 when unknown. */
    private static float fontSize(ContentRect r)
    {
        final float fs = (r.getTextStyle() == null) ? 0 : r.getTextStyle().getFontSize();
        return (fs > 0) ? fs : 1.0f;
    }

}
