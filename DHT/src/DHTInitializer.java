import java.util.Random;
import peersim.config.Configuration;
import peersim.core.Control;
import peersim.core.Network;
import peersim.core.Node;

public class DHTInitializer implements Control {

    private final int pid;
    private final Random random;

    public DHTInitializer(String prefix) {
        this.pid = Configuration.getPid(prefix + ".protocol");
        this.random = new Random();
    }

    @Override
    public boolean execute() {
        if (Network.size() == 0) {
            return false;
        }

        for (int i = 0; i < Network.size(); i++) {
            Node currentNode = Network.get(i);
            DHTProtocol protocol = (DHTProtocol) currentNode.getProtocol(pid);

            protocol.getNode().setNodeId(random.nextInt(10000));
            protocol.getNode().setActive(false);
            protocol.getNode().setLeftNeighbor(null);
            protocol.getNode().setRightNeighbor(null);
        }

        Node firstNode = Network.get(0);
        DHTProtocol firstProtocol = (DHTProtocol) firstNode.getProtocol(pid);

        firstProtocol.getNode().setActive(true);
        firstProtocol.getNode().setLeftNeighbor(firstNode);
        firstProtocol.getNode().setRightNeighbor(firstNode);

        System.out.println("=== Initialisation terminée ===");
        System.out.println("Premier nœud actif : " + firstProtocol.getNode().getNodeId());
        for (int i = 1; i < Network.size(); i++) {
            Node joiningNode = Network.get(i);
            DHTProtocol joiningProtocol = (DHTProtocol) joiningNode.getProtocol(pid);

            System.out.println("JOIN demandé pour le nœud : " + joiningProtocol.getNode().getNodeId());

            DHTMessage msg = new DHTMessage(MessageType.JOIN, joiningNode, joiningNode);

            peersim.edsim.EDSimulator.add(i, msg, firstNode, pid);
        }
        return false;
    }
}