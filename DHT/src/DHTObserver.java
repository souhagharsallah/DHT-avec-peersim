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
        System.out.println("=== Observation du reseau DHT ===");

        for (int i = 0; i < Network.size(); i++) {
            Node node = Network.get(i);
            DHTProtocol protocol = (DHTProtocol) node.getProtocol(pid);
            DHTNode dhtNode = protocol.getNode();

            String left = "null";
            String right = "null";

            if (dhtNode.getLeftNeighbor() != null) {
                DHTProtocol leftProtocol =
                        (DHTProtocol) dhtNode.getLeftNeighbor().getProtocol(pid);
                left = String.valueOf(leftProtocol.getNode().getNodeId());
            }

            if (dhtNode.getRightNeighbor() != null) {
                DHTProtocol rightProtocol =
                        (DHTProtocol) dhtNode.getRightNeighbor().getProtocol(pid);
                right = String.valueOf(rightProtocol.getNode().getNodeId());
            }

            System.out.println(
                    "Node " + i +
                            " | id=" + dhtNode.getNodeId() +
                            " | active=" + dhtNode.isActive() +
                            " | left=" + left +
                            " | right=" + right +
                            " | data=" + dhtNode.getDataStore()
            );
        }

        return false;
    }
}