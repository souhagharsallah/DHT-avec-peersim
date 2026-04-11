import peersim.core.Node;

public class DHTMessage {
    private MessageType type;
    private  Node sender;
    private Node targetNode;

    private String content;

    private Integer dataKey;
    private String dataValue;

    public DHTMessage(MessageType type, Node sender, Node targetNode) {
        this.type = type;
        this.sender = sender;
        this.targetNode = targetNode;
    }

    public DHTMessage(MessageType type, Node sender, Node targetNode, String content) {
        this.type = type;
        this.sender = sender;
        this.targetNode = targetNode;
        this.content = content;
    }

    public DHTMessage(MessageType type, Node sender, Integer dataKey, String dataValue) {
        this.type = type;
        this.sender = sender;
        this.targetNode = null;
        this.content = null;
        this.dataKey = dataKey;
        this.dataValue = dataValue;
    }

    public MessageType getType() {
        return type;
    }
    public Node getSender() {
        return sender;
    }

    public Node getTargetNode() {
        return targetNode;
    }

    public String getContent() {
        return content;
    }

    public Integer getDataKey() {
        return dataKey;
    }

    public String getDataValue() {
        return dataValue;
    }
}
