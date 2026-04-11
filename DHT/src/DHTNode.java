import peersim.core.Node;

public class DHTNode {
    private int nodeId;
    private Node leftNeighbor;
    private Node rightNeighbor;
    private boolean active;

    public DHTNode(int nodeId) {
        this.nodeId = nodeId;
        this.leftNeighbor = null;
        this.rightNeighbor = null;
        this.active = false;
    }

    public int getNodeId() {
        return nodeId;
    }

    public void setNodeId(int nodeId) {
        this.nodeId = nodeId;
    }

    public Node getLeftNeighbor() {
        return leftNeighbor;
    }

    public void setLeftNeighbor(Node leftNeighbor) {
        this.leftNeighbor = leftNeighbor;
    }

    public Node getRightNeighbor() {
        return rightNeighbor;
    }

    public void setRightNeighbor(Node rightNeighbor) {
        this.rightNeighbor = rightNeighbor;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}