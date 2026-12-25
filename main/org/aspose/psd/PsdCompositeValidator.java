package org.aspose.psd;

import org.aspose.psd.resources.UnknownResource;
import org.aspose.psd.resources.PsdResourceInfo;
import org.aspose.psd.sections.PsdImageDocumentState;
import org.aspose.psd.RawCompositeReader;

import java.util.List;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Represents a PSD image and provides access to its parsed resources and other metadata.
 * Only the relevant parts are shown; other members and methods remain unchanged.
 */
public class PsdCompositeValidator {
    // Placeholder for the internal document representation.
    private final PsdImageDocumentState document = PsdImageDocumentState.EMPTY;

    // Constructor and other members are assumed to be present.

    /**
     * Returns a read‑only list of parsed image resources, each represented by a {@link PsdResourceInfo}
     * instance. The underlying {@link UnknownResource} objects are converted to their public form via
     * {@link UnknownResource#toPublicInfo()}.
     *
     * @return a {@code List<PsdResourceInfo>} containing the parsed resources.
     */
    public List<PsdResourceInfo> getParsedResources() {
        return Arrays.stream(document.getImageResourcesSection().getResources())
                .map(UnknownResource::toPublicInfo)
                .collect(Collectors.toList());
    }

    // Existing methods such as hasMergedImageData(), getHeader(), getColorMode(),
    // getBitsPerChannel(), getChannelsCount(), getCompression(), etc., are unchanged.
}
