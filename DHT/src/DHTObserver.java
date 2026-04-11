import peersim.config.Configuration;
import peersim.core.Control;
import peersim.core.Network;
import peersim.core.Node;

public class DHTObserver implements Control {

    private final int pid;

    public DHTObserver(String prefix) {
        this.pid = Configuration.getPid(prefix + ".protocol");
    }

    @Override
    public boolean execute() {
        System.out.println("=== Observation du réseau DHT ===");

        for (int i = 0; i < Network.size(); i++) {
            Node n = Network.get(i);
            DHTProtocol p = (DHTProtocol) n.getProtocol(pid);
            DHTNode dhtNode = p.getNode();

            System.out.println(
                    "Node " + i +
                            " | id=" + dhtNode.getNodeId() +
                            " | active=" + dhtNode.isActive() +
                            " | left=" + (dhtNode.getLeftNeighbor() == null ? "null" : dhtNode.getLeftNeighbor().getID()) +
                            " | right=" + (dhtNode.getRightNeighbor() == null ? "null" : dhtNode.getRightNeighbor().getID())
            );
        }

        return false;
    }
}