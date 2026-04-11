import peersim.config.Configuration;
import peersim.core.Node;
import peersim.edsim.EDProtocol;
import peersim.transport.Transport;
import peersim.edsim.EDSimulator;
public class DHTProtocol implements EDProtocol {

    private DHTNode node;
    private String prefix;

    public DHTProtocol(String prefix) {
        this.node =new DHTNode(-1);
        this.prefix=prefix;
    }

    public DHTNode getNode() {
        return node;
    }

    @Override
    public void processEvent(Node currentNode, int pid, Object event) {
        if (!(event instanceof DHTMessage)) {
            return;
        }

        DHTMessage msg = (DHTMessage) event;

        switch (msg.getType()) {
            case JOIN:
                handleJoinMessage(currentNode, pid, msg);
                break;

            case LEAVE:
                handleLeaveMessage(currentNode, pid, msg);
                break;

            default:
                break;
        }
    }

    private void handleJoinMessage(Node currentNode, int pid, DHTMessage msg) {

        System.out.println("JOIN reçu au noeud courant");

        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        Node joiningNode = msg.getJoiningNode();
        DHTProtocol joiningProtocol = (DHTProtocol) joiningNode.getProtocol(pid);
        if (joiningProtocol.getNode().isActive()) {
            System.out.println("Le noeud "+joiningProtocol.getNode().getNodeId()+" est déjà actif dans l'anneau.");
            return;
        }
        int currentId = currentProtocol.getNode().getNodeId();
        int joiningId = joiningProtocol.getNode().getNodeId();

        System.out.println("Noeud courant : " + currentId);
        System.out.println("Noeud qui veut rejoindre : " + joiningId);

        if (joiningNode == currentNode) {
            System.out.println("Le noeud essaye de se rejoindre lui-même, ignoré.");
            return;
        }

        Node rightNode = currentProtocol.getNode().getRightNeighbor();

        if (rightNode == null) {
            System.out.println("Erreur : le voisin droit du noeud courant est null.");
            return;
        }

        if (rightNode == currentNode) {
            System.out.println("Anneau à un seul noeud, insertion directe.");
            insertBetween(currentNode, joiningNode, currentNode, pid);
            System.out.println("Noeud inséré avec succès.");
            return;
        }

        DHTProtocol rightProtocol = (DHTProtocol) rightNode.getProtocol(pid);
        int rightId = rightProtocol.getNode().getNodeId();

        if (isBetween(joiningId, currentId, rightId)) {
            System.out.println("La position correcte est trouvée entre " + currentId + " et " + rightId);
            insertBetween(currentNode, joiningNode, rightNode, pid);
            System.out.println("Nœud inséré avec succès.");
        } else {
            System.out.println("Le nœud ne doit pas être inséré ici, transfert au voisin droit : " + rightId);
            EDSimulator.add(1, msg, rightNode, pid);
        }
    }
    private void handleLeaveMessage(Node currentNode, int pid, DHTMessage msg) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);

        Node leftNode = currentProtocol.getNode().getLeftNeighbor();
        Node rightNode = currentProtocol.getNode().getRightNeighbor();

        if (leftNode == null || rightNode == null) {
            return;
        }

        if (leftNode == currentNode && rightNode == currentNode) {
            currentProtocol.getNode().setLeftNeighbor(null);
            currentProtocol.getNode().setRightNeighbor(null);
            currentProtocol.getNode().setActive(false);
            return;
        }

        DHTProtocol leftProtocol = (DHTProtocol) leftNode.getProtocol(pid);
        DHTProtocol rightProtocol = (DHTProtocol) rightNode.getProtocol(pid);

        leftProtocol.getNode().setRightNeighbor(rightNode);
        rightProtocol.getNode().setLeftNeighbor(leftNode);

        currentProtocol.getNode().setLeftNeighbor(null);
        currentProtocol.getNode().setRightNeighbor(null);
        currentProtocol.getNode().setActive(false);
    }
    private boolean isBetween(int newId, int currentId, int rightId) {
        if (currentId < rightId) {
            return newId > currentId && newId < rightId;
        }
        else {
            return newId > currentId || newId < rightId;
        }
    }
    private void insertBetween(Node leftNode, Node newNode, Node rightNode, int pid) {
        DHTProtocol leftProtocol = (DHTProtocol) leftNode.getProtocol(pid);
        DHTProtocol newProtocol = (DHTProtocol) newNode.getProtocol(pid);
        DHTProtocol rightProtocol = (DHTProtocol) rightNode.getProtocol(pid);

        newProtocol.getNode().setLeftNeighbor(leftNode);
        newProtocol.getNode().setRightNeighbor(rightNode);
        newProtocol.getNode().setActive(true);

        leftProtocol.getNode().setRightNeighbor(newNode);
        rightProtocol.getNode().setLeftNeighbor(newNode);
    }
    @Override
    public Object clone() {
        DHTProtocol clone =new DHTProtocol(this.prefix);
        clone.node.setLeftNeighbor(this.node.getLeftNeighbor());
        clone.node.setRightNeighbor(this.node.getRightNeighbor());
        clone.node.setActive(this.node.isActive());
        clone.node.setNodeId(this.node.getNodeId());
        return clone;
    }
}
