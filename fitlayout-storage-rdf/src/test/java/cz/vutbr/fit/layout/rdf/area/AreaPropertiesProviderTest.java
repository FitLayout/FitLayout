/**
 * AreaPropertiesProviderTest.java
 */
package cz.vutbr.fit.layout.rdf.area;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.impl.DynamicModelFactory;
import org.eclipse.rdf4j.model.util.Values;
import org.eclipse.rdf4j.repository.RepositoryConnection;
import org.junit.Test;

import cz.vutbr.fit.layout.impl.DefaultArea;
import cz.vutbr.fit.layout.impl.DefaultBox;
import cz.vutbr.fit.layout.model.Area;
import cz.vutbr.fit.layout.model.Box;
import cz.vutbr.fit.layout.model.Color;
import cz.vutbr.fit.layout.model.Rectangular;
import cz.vutbr.fit.layout.ontology.BOX;
import cz.vutbr.fit.layout.ontology.SEGM;
import cz.vutbr.fit.layout.rdf.RDFStorage;

/**
 * Tests for {@link AreaPropertiesProvider}.
 */
public class AreaPropertiesProviderTest
{
    private static final String NS = "http://example.org/";

    private static DefaultBox box(int order, String text, Color color, String family, String tag)
    {
        DefaultBox box = new DefaultBox();
        box.setOrder(order);
        box.setType(Box.Type.TEXT_CONTENT);
        box.setOwnText(text);
        box.setColor(color);
        box.setFontFamily(family);
        box.setTagName(tag);
        box.setBounds(new Rectangular(0, 0, 10, 10));
        box.setVisualBounds(new Rectangular(0, 0, 10, 10));
        return box;
    }

    private static String value(Model model, IRI subj, IRI pred)
    {
        var vals = model.filter(subj, pred, null).objects();
        assertTrue("at most one value of " + pred, vals.size() <= 1);
        return vals.isEmpty() ? null : vals.iterator().next().stringValue();
    }

    @Test
    public void styleAndEffectiveBackground()
    {
        // root (no background) > block (#eeeeee) > leaf (no background, two boxes)
        DefaultArea root = new DefaultArea(new Rectangular(0, 0, 200, 100));
        DefaultArea block = new DefaultArea(new Rectangular(0, 0, 200, 50));
        block.setBackgroundColor(new Color(0xee, 0xee, 0xee));
        DefaultArea leaf = new DefaultArea(new Rectangular(0, 0, 100, 10));
        leaf.addBox(box(1, ", ", Color.BLACK, "Arial", "span"));
        leaf.addBox(box(2, "Dr Mahum", new Color(255, 0, 0), "Times", "a"));
        root.appendChild(block);
        block.appendChild(leaf);

        Map<Area, IRI> iris = new IdentityHashMap<>();
        iris.put(root, Values.iri(NS, "root"));
        iris.put(block, Values.iri(NS, "block"));
        iris.put(leaf, Values.iri(NS, "leaf"));

        Model model = new DynamicModelFactory().createEmptyModel();
        new AreaPropertiesProvider().addProperties(root, iris::get, model);

        IRI l = iris.get(leaf);
        assertEquals("#ff0000", value(model, l, BOX.color));
        assertEquals("Times", value(model, l, BOX.fontFamily));
        assertEquals("a", value(model, l, BOX.htmlTagName));
        assertEquals("#eeeeee", value(model, l, SEGM.effectiveBackgroundColor));
        assertEquals("#eeeeee", value(model, iris.get(block), SEGM.effectiveBackgroundColor));
        assertEquals("#ffffff", value(model, iris.get(root), SEGM.effectiveBackgroundColor));
        // no boxes -> no style
        assertEquals(null, value(model, iris.get(block), BOX.color));
        assertEquals(null, value(model, iris.get(root), BOX.htmlTagName));

        Model styleOnly = new DynamicModelFactory().createEmptyModel();
        new AreaPropertiesProvider(true, false).addProperties(root, iris::get, styleOnly);
        assertTrue(styleOnly.filter(null, SEGM.effectiveBackgroundColor, null).isEmpty());
        assertEquals("#ff0000", value(styleOnly, l, BOX.color));
    }

    @Test
    public void removeQueryReplacesOnlyGivenProperties()
    {
        RDFStorage storage = RDFStorage.createMemory(null);
        IRI tree = Values.iri(NS, "tree");
        IRI other = Values.iri(NS, "otherTree");
        IRI a = Values.iri(NS, "a");
        IRI b = Values.iri(NS, "b");
        Model m = new DynamicModelFactory().createEmptyModel();
        m.add(a, SEGM.belongsTo, tree);
        m.add(a, BOX.color, Values.literal("#000000"));
        m.add(a, BOX.backgroundColor, Values.literal("#eeeeee"));
        m.add(a, SEGM.effectiveBackgroundColor, Values.literal("#eeeeee"));
        storage.insertGraph(m, tree);
        Model m2 = new DynamicModelFactory().createEmptyModel();
        m2.add(b, SEGM.belongsTo, other);
        m2.add(b, BOX.color, Values.literal("#000000"));
        storage.insertGraph(m2, other);

        storage.execSparqlUpdate(AreaPropertiesProvider.getRemoveQuery(tree, List.of(BOX.color)));

        try (RepositoryConnection con = storage.getConnection()) {
            assertFalse(con.hasStatement(a, BOX.color, null, false, tree));
            assertTrue(con.hasStatement(a, BOX.backgroundColor, null, false, tree));
            assertTrue(con.hasStatement(a, SEGM.effectiveBackgroundColor, null, false, tree));
            assertTrue(con.hasStatement(b, BOX.color, null, false, other));
        }
        storage.close();
    }

}
