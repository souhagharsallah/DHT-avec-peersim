import peersim.core.Node;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.LinkedList;

public class DHTNode {
    private int nodeId;
    private Node leftNeighbor;
    private Node rightNeighbor;
    private boolean active;
    private Map<Integer, String> dataStore;
    private boolean joinBusy;
    private Queue<DHTMessage> joinQueue;
    private Map<Integer, Node> learnedLinks;

    public DHTNode(int nodeId) {
        this.nodeId = nodeId;
        this.leftNeighbor = null;
        this.rightNeighbor = null;
        this.active = false;
        this.dataStore = new HashMap<>();
        this.joinBusy=false;
        this.joinQueue = new LinkedList<>();
        this.learnedLinks = new HashMap<>();
    }

    public Queue<DHTMessage> getJoinQueue() {
        return joinQueue;
    }

    public void enqueueJoin(DHTMessage msg) {
        joinQueue.add(msg);
    }

    public DHTMessage dequeueJoin() {
        return joinQueue.poll();
    }

    public boolean hasPendingJoin() {
        return !joinQueue.isEmpty();
    }
    public boolean isJoinBusy() {
        return joinBusy;
    }

    public void setJoinBusy(boolean joinBusy) {
        this.joinBusy = joinBusy;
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

    public Map<Integer, String> getDataStore() {
        return dataStore;
    }

    public void putData(int key, String value) {
        dataStore.put(key, value);
    }

    public String getData(int key) {
        return dataStore.get(key);
    }

    public boolean containsData(int key) {
        return dataStore.containsKey(key);
    }
    public Map<Integer, Node> getLearnedLinks() {
        return learnedLinks;
    }

    public void addLearnedLink(int nodeId, Node node) {
        if (node != null && nodeId != this.nodeId) {
            learnedLinks.put(nodeId, node);
        }
    }

    public void removeLearnedLink(int nodeId) {
        learnedLinks.remove(nodeId);
    }

    public void clearLearnedLinks() {
        learnedLinks.clear();
    }

}