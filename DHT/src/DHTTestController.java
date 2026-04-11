import peersim.config.Configuration;
import peersim.core.Control;
import peersim.core.Network;
import peersim.core.Node;
import peersim.edsim.EDSimulator;

public class DHTTestController implements Control {

    private final int pid;
    private boolean alreadyExecuted = false;

    public DHTTestController(String prefix) {
        this.pid = Configuration.getPid(prefix + ".protocol");
    }

    @Override
    public boolean execute() {
        if (alreadyExecuted) {
            return false;
        }
        alreadyExecuted = true;

        System.out.println("=== LANCEMENT DES TESTS DHT ===");

        if (Network.size() < 3) {
            System.out.println("Il faut au moins 3 noeuds pour ce scenario.");
            return false;
        }

        printRingState("ETAT INITIAL APRES JOIN");

        // 1) test routage simple
        testRoutingScenario();

        // 2) test stockage PUT
        testPutScenario();

        // 3) test lecture GET
        testGetScenario();

        // 4) test leave
        testLeaveScenario();

        // 5) test routage apres leave
        testRoutingAfterLeave();

        return false;
    }

    private void testRoutingScenario() {
        Node senderNode = findFirstActiveNode();
        Node receiverNode = findLastActiveNodeDifferentFrom(senderNode);

        if (senderNode == null || receiverNode == null) {
            System.out.println("Impossible de lancer le test ROUTE.");
            return;
        }

        DHTProtocol senderProtocol = (DHTProtocol) senderNode.getProtocol(pid);
        DHTProtocol receiverProtocol = (DHTProtocol) receiverNode.getProtocol(pid);

        System.out.println("=== TEST ROUTAGE AVANT LEAVE ===");
        System.out.println("Source : " + senderProtocol.getNode().getNodeId());
        System.out.println("Destination : " + receiverProtocol.getNode().getNodeId());

        DHTMessage msg = new DHTMessage(
                MessageType.ROUTE,
                senderNode,
                receiverNode,
                "Message avant leave"
        );

        EDSimulator.add(1, msg, senderNode, pid);
    }

    private void testPutScenario() {
        Node senderNode = findFirstActiveNode();

        if (senderNode == null) {
            System.out.println("Impossible de lancer le test PUT.");
            return;
        }

        DHTProtocol senderProtocol = (DHTProtocol) senderNode.getProtocol(pid);

        int testKey = 5000;
        String testValue = "temperature=22";

        System.out.println("=== TEST PUT ===");
        System.out.println("Noeud initiateur : " + senderProtocol.getNode().getNodeId());
        System.out.println("Cle : " + testKey + " | Valeur : " + testValue);

        DHTMessage putMsg = new DHTMessage(
                MessageType.PUT,
                senderNode,
                testKey,
                testValue
        );

        EDSimulator.add(15, putMsg, senderNode, pid);
    }

    private void testGetScenario() {
        Node senderNode = findFirstActiveNode();

        if (senderNode == null) {
            System.out.println("Impossible de lancer le test GET.");
            return;
        }

        DHTProtocol senderProtocol = (DHTProtocol) senderNode.getProtocol(pid);

        int testKey = 5000;

        System.out.println("=== TEST GET ===");
        System.out.println("Noeud initiateur : " + senderProtocol.getNode().getNodeId());
        System.out.println("Cle demandee : " + testKey);

        DHTMessage getMsg = new DHTMessage(
                MessageType.GET,
                senderNode,
                testKey,
                null
        );

        EDSimulator.add(35, getMsg, senderNode, pid);
    }

    private void testLeaveScenario() {
        Node leavingNode = findMiddleActiveNode();

        if (leavingNode == null) {
            System.out.println("Impossible de choisir un noeud pour LEAVE.");
            return;
        }

        DHTProtocol leavingProtocol = (DHTProtocol) leavingNode.getProtocol(pid);

        System.out.println("=== TEST LEAVE ===");
        System.out.println("Noeud qui quitte : " + leavingProtocol.getNode().getNodeId());

        DHTMessage leaveMsg = new DHTMessage(
                MessageType.LEAVE,
                leavingNode,
                leavingNode,
                "Leave request"
        );

        EDSimulator.add(60, leaveMsg, leavingNode, pid);
    }

    private void testRoutingAfterLeave() {
        Node senderNode = findFirstActiveNode();
        Node receiverNode = findLastActiveNodeDifferentFrom(senderNode);

        if (senderNode == null || receiverNode == null) {
            System.out.println("Impossible de preparer le test ROUTE apres LEAVE.");
            return;
        }

        DHTProtocol senderProtocol = (DHTProtocol) senderNode.getProtocol(pid);
        DHTProtocol receiverProtocol = (DHTProtocol) receiverNode.getProtocol(pid);

        System.out.println("=== TEST ROUTAGE APRES LEAVE ===");
        System.out.println("Source : " + senderProtocol.getNode().getNodeId());
        System.out.println("Destination : " + receiverProtocol.getNode().getNodeId());

        DHTMessage msg = new DHTMessage(
                MessageType.ROUTE,
                senderNode,
                receiverNode,
                "Message apres leave"
        );

        EDSimulator.add(85, msg, senderNode, pid);
    }

    private Node findFirstActiveNode() {
        for (int i = 0; i < Network.size(); i++) {
            Node n = Network.get(i);
            DHTProtocol p = (DHTProtocol) n.getProtocol(pid);
            if (p.getNode().isActive()) {
                return n;
            }
        }
        return null;
    }

    private Node findLastActiveNodeDifferentFrom(Node excluded) {
        for (int i = Network.size() - 1; i >= 0; i--) {
            Node n = Network.get(i);
            DHTProtocol p = (DHTProtocol) n.getProtocol(pid);
            if (p.getNode().isActive() && n != excluded) {
                return n;
            }
        }
        return null;
    }

    private Node findMiddleActiveNode() {
        int activeCount = 0;

        for (int i = 0; i < Network.size(); i++) {
            DHTProtocol p = (DHTProtocol) Network.get(i).getProtocol(pid);
            if (p.getNode().isActive()) {
                activeCount++;
            }
        }

        if (activeCount < 3) {
            return null;
        }

        int middleIndex = activeCount / 2;
        int current = 0;

        for (int i = 0; i < Network.size(); i++) {
            Node n = Network.get(i);
            DHTProtocol p = (DHTProtocol) n.getProtocol(pid);
            if (p.getNode().isActive()) {
                if (current == middleIndex) {
                    return n;
                }
                current++;
            }
        }

        return null;
    }

    private void printRingState(String title) {
        System.out.println("=== " + title + " ===");

        for (int i = 0; i < Network.size(); i++) {
            Node n = Network.get(i);
            DHTProtocol p = (DHTProtocol) n.getProtocol(pid);
            DHTNode dhtNode = p.getNode();

            String left = "null";
            String right = "null";

            if (dhtNode.getLeftNeighbor() != null) {
                DHTProtocol lp = (DHTProtocol) dhtNode.getLeftNeighbor().getProtocol(pid);
                left = String.valueOf(lp.getNode().getNodeId());
            }

            if (dhtNode.getRightNeighbor() != null) {
                DHTProtocol rp = (DHTProtocol) dhtNode.getRightNeighbor().getProtocol(pid);
                right = String.valueOf(rp.getNode().getNodeId());
            }

            System.out.println(
                    "Node index=" + i +
                            " | id=" + dhtNode.getNodeId() +
                            " | active=" + dhtNode.isActive() +
                            " | left=" + left +
                            " | right=" + right +
                            " | data=" + dhtNode.getDataStore()
            );
        }
    }
}