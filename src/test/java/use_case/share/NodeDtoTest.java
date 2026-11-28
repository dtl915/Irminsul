package use_case.share;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import entity.ConceptNode;

/** Tests for {@link NodeDto}. */
class NodeDtoTest {

    /** {@link NodeDto#from} copies every field of the node, with the state as its name. */
    @Test
    void fromCopiesEveryField() {
        ConceptNode node = new ConceptNode("n", "Groups", "A set with an operation.",
                ConceptNode.States.MASTERED, true);

        assertEquals(new NodeDto("n", "Groups", "A set with an operation.", "MASTERED", true),
                NodeDto.from(node));
    }
}
