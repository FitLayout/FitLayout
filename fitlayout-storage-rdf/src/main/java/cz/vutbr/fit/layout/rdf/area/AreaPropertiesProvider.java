/**
 * AreaPropertiesProvider.java
 *
 * Created on 21. 12. 2026 by burgetr
 */
package cz.vutbr.fit.layout.rdf.area;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.impl.DynamicModelFactory;
import org.eclipse.rdf4j.model.util.Values;

import cz.vutbr.fit.layout.api.AreaUtils;
import cz.vutbr.fit.layout.api.Parameter;
import cz.vutbr.fit.layout.api.ServiceException;
import cz.vutbr.fit.layout.impl.BaseArtifactService;
import cz.vutbr.fit.layout.impl.ParameterBoolean;
import cz.vutbr.fit.layout.model.Area;
import cz.vutbr.fit.layout.model.AreaTree;
import cz.vutbr.fit.layout.model.Artifact;
import cz.vutbr.fit.layout.model.Box;
import cz.vutbr.fit.layout.model.Color;
import cz.vutbr.fit.layout.ontology.BOX;
import cz.vutbr.fit.layout.ontology.SEGM;
import cz.vutbr.fit.layout.rdf.RDFArtifactRepository;
import cz.vutbr.fit.layout.rdf.Serialization;
import cz.vutbr.fit.layout.rdf.ServiceRecords;
import cz.vutbr.fit.layout.rdf.StorageException;
import cz.vutbr.fit.layout.rdf.model.RDFArea;
import cz.vutbr.fit.layout.rdf.model.RDFAreaTree;

/**
 * A service that adds style properties to every area of an existing RDF area tree. These properties
 * are normally available on boxes only:
 * <ul>
 * <li>{@code box:color}, {@code box:fontFamily} and {@code box:htmlTagName} copied from the dominant
 * box of the area ({@link AreaUtils#getDominantBox(Area)}); areas without boxes get none,</li>
 * <li>{@code segm:effectiveBackgroundColor}: the background colour as displayed
 * ({@link Area#getEffectiveBackgroundColor()}: the nearest ancestor-or-self area with a background
 * colour, white at the root). {@code box:backgroundColor} remains the area's own background.</li>
 * </ul>
 * The service only adds triples to the area tree context; the area tree itself is not changed.
 * Values written by a previous run of the service are replaced, so the service may be run repeatedly.
 *
 * @author burgetr
 */
public class AreaPropertiesProvider extends BaseArtifactService
{
    private boolean style;
    private boolean effectiveBackground;

    public AreaPropertiesProvider()
    {
        this.style = true;
        this.effectiveBackground = true;
    }

    public AreaPropertiesProvider(boolean style, boolean effectiveBackground)
    {
        this.style = style;
        this.effectiveBackground = effectiveBackground;
    }

    public boolean getStyle()
    {
        return style;
    }

    public void setStyle(boolean style)
    {
        this.style = style;
    }

    public boolean getEffectiveBackground()
    {
        return effectiveBackground;
    }

    public void setEffectiveBackground(boolean effectiveBackground)
    {
        this.effectiveBackground = effectiveBackground;
    }

    @Override
    public String getId()
    {
        return "FitLayout.AreaProperties";
    }

    @Override
    public String getName()
    {
        return "Add Style Properties to Areas";
    }

    @Override
    public String getDescription()
    {
        return "Adds the text color, font family and HTML tag name of the dominant box and the effective "
                + "background color to every area in the RDF area tree.";
    }

    @Override
    public List<Parameter> defineParams()
    {
        return List.of(
                new ParameterBoolean("style", "Add color, font family and HTML tag name of the dominant box"),
                new ParameterBoolean("effectiveBackground", "Add the effective background color"));
    }

    @Override
    public IRI getConsumes()
    {
        return SEGM.AreaTree;
    }

    @Override
    public IRI getProduces()
    {
        return null;
    }

    @Override
    public String getCategory()
    {
        return "Style";
    }

    @Override
    public Artifact process(Artifact input) throws ServiceException
    {
        if (input != null && input instanceof RDFAreaTree)
        {
            var repo = getServiceManager().getArtifactRepository();
            if (repo instanceof RDFArtifactRepository)
            {
                final IRI treeIri = input.getIri();
                Model model = (new DynamicModelFactory()).createEmptyModel();
                addProperties(((AreaTree) input).getRoot(), a -> ((RDFArea) a).getIri(), model);
                ServiceRecords.addRecord(model, treeIri, this);
                var storage = ((RDFArtifactRepository) repo).getStorage();
                try {
                    final List<IRI> props = getWrittenProperties();
                    if (!props.isEmpty())
                        storage.execSparqlUpdate(getRemoveQuery(treeIri, props));
                    storage.execSparqlUpdate(ServiceRecords.getRemoveQuery(treeIri, getId()));
                    storage.insertGraph(model, treeIri);
                } catch (StorageException e) {
                    throw new ServiceException(e);
                }
                return null;
            }
            else
                throw new ServiceException("RDFArtifactRepository is required for storing the area properties");
        }
        else
            throw new ServiceException("Source artifact not specified or not an RDF area tree");
    }

    /**
     * Adds the property triples of an area subtree to a model.
     * @param root the subtree root
     * @param iris assigns the IRI to an area
     * @param model the target model
     */
    public void addProperties(Area root, Function<Area, IRI> iris, Model model)
    {
        final IRI subj = iris.apply(root);
        if (style)
        {
            final Box box = AreaUtils.getDominantBox(root);
            if (box != null)
            {
                if (box.getColor() != null)
                    model.add(subj, BOX.color, Values.literal(Serialization.colorString(box.getColor())));
                if (box.getFontFamily() != null)
                    model.add(subj, BOX.fontFamily, Values.literal(box.getFontFamily()));
                if (box.getTagName() != null)
                    model.add(subj, BOX.htmlTagName, Values.literal(box.getTagName()));
            }
        }
        if (effectiveBackground)
        {
            final Color bg = root.getEffectiveBackgroundColor();
            if (bg != null)
                model.add(subj, SEGM.effectiveBackgroundColor, Values.literal(Serialization.colorString(bg)));
        }
        for (Area child : root.getChildren())
            addProperties(child, iris, model);
    }

    /**
     * The properties written by the current configuration.
     */
    private List<IRI> getWrittenProperties()
    {
        List<IRI> ret = new ArrayList<>();
        if (style)
        {
            ret.add(BOX.color);
            ret.add(BOX.fontFamily);
            ret.add(BOX.htmlTagName);
        }
        if (effectiveBackground)
            ret.add(SEGM.effectiveBackgroundColor);
        return ret;
    }

    /**
     * A SPARQL update that removes the given properties of the areas of a tree from the tree context.
     */
    public static String getRemoveQuery(IRI treeIri, List<IRI> props)
    {
        StringBuilder plist = new StringBuilder();
        for (IRI p : props)
        {
            if (plist.length() > 0) plist.append(", ");
            plist.append('<').append(p.stringValue()).append('>');
        }
        final String t = "<" + treeIri.stringValue() + ">";
        return "DELETE { GRAPH " + t + " { ?a ?p ?v } } WHERE { GRAPH " + t + " { "
                + "?a <" + SEGM.belongsTo.stringValue() + "> " + t + " . ?a ?p ?v . "
                + "FILTER(?p IN (" + plist + ")) } }";
    }

}
