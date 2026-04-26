/**
 * Tests unitaires basiques de DHTNode et DHTProtocol, EN DEHORS de PeerSim.
 *
 * Utilité : vérifier que les getters/setters et le clone() fonctionnent
 * sans avoir à lancer toute la simulation. Pratique pour debugger isolément.
 *
 * Pour lancer la VRAIE simulation distribuée, utiliser :
 *   java -cp "lib/peersim.jar;lib/djep.jar;lib/jep.jar;out/production/DHT" peersim.Simulator dht.cfg
 */
public class Main {
    public static void main(String[] args) {

        System.out.println("===== TEST DHTNode =====");
        DHTNode dhtNode = new DHTNode(10);

        System.out.println("nodeId attendu = 10, obtenu = " + dhtNode.getNodeId());
        System.out.println("left attendu = null, obtenu = " + dhtNode.getLeftNeighbor());
        System.out.println("right attendu = null, obtenu = " + dhtNode.getRightNeighbor());
        System.out.println("active attendu = false, obtenu = " + dhtNode.isActive());

        dhtNode.setNodeId(20);
        dhtNode.setActive(true);

        System.out.println("Après modification :");
        System.out.println("nodeId attendu = 20, obtenu = " + dhtNode.getNodeId());
        System.out.println("active attendu = true, obtenu = " + dhtNode.isActive());

        System.out.println();
        System.out.println("===== TEST DHTProtocol =====");
        DHTProtocol protocol = new DHTProtocol("protocol.dht");

        System.out.println("nodeId attendu = -1, obtenu = " + protocol.getNode().getNodeId());
        System.out.println("left attendu = null, obtenu = " + protocol.getNode().getLeftNeighbor());
        System.out.println("right attendu = null, obtenu = " + protocol.getNode().getRightNeighbor());
        System.out.println("active attendu = false, obtenu = " + protocol.getNode().isActive());

        protocol.getNode().setNodeId(25);
        protocol.getNode().setActive(true);

        System.out.println("Après modification protocol :");
        System.out.println("nodeId attendu = 25, obtenu = " + protocol.getNode().getNodeId());
        System.out.println("active attendu = true, obtenu = " + protocol.getNode().isActive());

        System.out.println();
        System.out.println("===== TEST clone() =====");
        // Note : le clone retourne un objet VIERGE (pid=-1, pas actif, pas de voisins).
        // C'est volontaire : voir explication dans DHTProtocol.clone().
        DHTProtocol cloned = (DHTProtocol) protocol.clone();

        System.out.println("Clone nodeId attendu = -1 (vierge), obtenu = " + cloned.getNode().getNodeId());
        System.out.println("Clone active attendu = false (vierge), obtenu = " + cloned.getNode().isActive());
        System.out.println("Clone left attendu = null, obtenu = " + cloned.getNode().getLeftNeighbor());
        System.out.println("Clone right attendu = null, obtenu = " + cloned.getNode().getRightNeighbor());

        System.out.println();
        System.out.println("===== FIN TEST =====");
    }
}