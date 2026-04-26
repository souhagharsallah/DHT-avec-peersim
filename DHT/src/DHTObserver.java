import peersim.config.Configuration;
import peersim.core.Control;
import peersim.core.Network;
import peersim.core.Node;

/**
 * Observateur périodique : affiche l'état de l'anneau DHT à intervalles réguliers.
 *
 * Configuré dans dht.cfg via "control.observer.step" (ex. step 10 = toutes les 10 unités de temps).
 * S'exécute donc PLUSIEURS fois pendant la simulation, ce qui permet de voir
 * l'anneau se construire (JOIN successifs), puis se modifier (LEAVE),
 * et de vérifier que les données sont bien stockées sur les bons noeuds.
 */
public class DHTObserver implements Control {

    private final int pid;

    public DHTObserver(String prefix) {
        this.pid = Configuration.getPid(prefix + ".protocol");
    }

    @Override
    public boolean execute() {
        System.out.println("=== Observation du réseau DHT ===");

        int activeCount = 0;

        for (int i = 0; i < Network.size(); i++) {
            Node node = Network.get(i);
            DHTProtocol protocol = (DHTProtocol) node.getProtocol(pid);
            DHTNode dhtNode = protocol.getNode();

            if (dhtNode.isActive()) {
                activeCount++;
            }

            // On affiche les IDs LOGIQUES des voisins (pas l'ID PeerSim brut)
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

        System.out.println("Total actifs : " + activeCount + "/" + Network.size());
        return false;
    }
}