/**
 * TextBlocksProvider.java
 *
 * Created on 22. 12. 2026 by burgetr
 */
package cz.vutbr.fit.layout.text.chunks;

import java.util.LinkedHashSet;
import java.util.List;

import org.eclipse.rdf4j.model.IRI;

import cz.vutbr.fit.layout.api.AreaConcatenator;
import cz.vutbr.fit.layout.api.Concatenators;
import cz.vutbr.fit.layout.api.Parameter;
import cz.vutbr.fit.layout.api.ServiceException;
import cz.vutbr.fit.layout.impl.BaseArtifactService;
import cz.vutbr.fit.layout.impl.DefaultChunkSet;
import cz.vutbr.fit.layout.impl.ParameterBoolean;
import cz.vutbr.fit.layout.model.AreaTree;
import cz.vutbr.fit.layout.model.Artifact;
import cz.vutbr.fit.layout.model.ChunkSet;
import cz.vutbr.fit.layout.model.TextChunk;
import cz.vutbr.fit.layout.ontology.SEGM;

/**
 * Creates a chunk set of text blocks: the texts of the leaf areas with the lines of wrapped texts
 * joined ({@link TextBlocksSource}). Every chunk lists its line areas as its source areas.
 *
 * @author burgetr
 */
public class TextBlocksProvider extends BaseArtifactService
{
    private boolean layoutSpaces;

    public TextBlocksProvider()
    {
        this.layoutSpaces = true;
    }

    public boolean getLayoutSpaces()
    {
        return layoutSpaces;
    }

    public void setLayoutSpaces(boolean layoutSpaces)
    {
        this.layoutSpaces = layoutSpaces;
    }

    @Override
    public String getId()
    {
        return "FitLayout.TextBlocks";
    }

    @Override
    public String getName()
    {
        return "Text blocks (wrapped lines joined)";
    }

    @Override
    public String getDescription()
    {
        return "Creates one text chunk per text block: a leaf area text or a wrapped text joined from its lines.";
    }

    @Override
    public List<Parameter> defineParams()
    {
        return List.of(new ParameterBoolean("layoutSpaces",
                "Join the boxes of a line with a space only where the page layout shows one (as CompleteText layoutSpaces)"));
    }

    @Override
    public IRI getConsumes()
    {
        return SEGM.AreaTree;
    }

    @Override
    public IRI getProduces()
    {
        return SEGM.ChunkSet;
    }

    @Override
    public Artifact process(Artifact input) throws ServiceException
    {
        if (input != null && input instanceof AreaTree)
            return extractChunks((AreaTree) input);
        else
            throw new ServiceException("Source artifact not specified or not an area tree");
    }

    /**
     * Creates the concatenator used for the line texts.
     * @return the area concatenator
     */
    public AreaConcatenator createConcatenator()
    {
        if (layoutSpaces)
            return new Concatenators.LayoutAreaConcatenator(new Concatenators.LayoutBoxConcatenator());
        else
            return new Concatenators.SeparatedAreaConcatenator(" ", Concatenators.getDefaultBoxConcatenator());
    }

    //==================================================================================

    private ChunkSet extractChunks(AreaTree atree)
    {
        final TextBlocksSource csrc = new TextBlocksSource(atree.getRoot(), createConcatenator());
        List<TextChunk> chunks = csrc.getTextChunks();
        DefaultChunkSet ret = new DefaultChunkSet(atree.getIri(), new LinkedHashSet<>(chunks)); // keeps the block order (documentOrder)
        ret.setPageIri(atree.getPageIri());
        ret.setLabel(getId());
        ret.setCreator(getId());
        ret.setCreatorParams(getParamString());
        return ret;
    }

}
