import peersim.core.Node;

public class DHTMessage {
    private MessageType type;
    public Node sender;
    public Node joiningNode;
    public DHTMessage(MessageType type, Node sender, Node joiningNode) {
        this.type = type;
        this.sender = sender;
        this.joiningNode = joiningNode;
    }

    public MessageType getType() {
        return type;
    }
    public Node getSender() {
        return sender;
    }

    public Node getJoiningNode() {
        return joiningNode;
    }
}
