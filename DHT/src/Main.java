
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
        DHTProtocol cloned = (DHTProtocol) protocol.clone();

        System.out.println("Clone nodeId attendu = 25, obtenu = " + cloned.getNode().getNodeId());
        System.out.println("Clone active attendu = true, obtenu = " + cloned.getNode().isActive());
        System.out.println("Clone left attendu = null, obtenu = " + cloned.getNode().getLeftNeighbor());
        System.out.println("Clone right attendu = null, obtenu = " + cloned.getNode().getRightNeighbor());

        System.out.println();
        System.out.println("===== FIN TEST =====");
    }
}