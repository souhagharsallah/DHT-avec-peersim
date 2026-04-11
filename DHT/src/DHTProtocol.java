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

            case ROUTE:
                handleRouteMessage(currentNode, pid, msg);
                break;

            case PUT:
                handlePutMessage(currentNode, pid, msg);
                break;

            case GET:
                handleGetMessage(currentNode, pid, msg);
                break;

            case GET_RESPONSE:
                handleGetResponse(currentNode, pid, msg);
                break;

            case REPLICATE:
                handleReplicateMessage(currentNode, pid, msg);
                break;


            default:
                break;
        }
    }

    private void handleJoinMessage(Node currentNode, int pid, DHTMessage msg) {

        System.out.println("JOIN reçu au noeud courant");

        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        Node joiningNode = msg.getTargetNode();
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

    private void handleRouteMessage(Node currentNode, int pid, DHTMessage msg) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        int currentId = currentProtocol.getNode().getNodeId();

        Node targetNode = msg.getTargetNode();

        if (targetNode == null) {
            System.out.println("Erreur : targetNode est null.");
            return;
        }

        DHTProtocol targetProtocol = (DHTProtocol) targetNode.getProtocol(pid);
        int targetId = targetProtocol.getNode().getNodeId();

        System.out.println("ROUTE reçu au noeud " + currentId + ", destination = " + targetId);

        // Si le message est arrivé au bon noeud => DELIVER
        if (currentNode == targetNode) {
            System.out.println("DELIVER au noeud " + currentId);

            if (msg.getContent() != null) {
                System.out.println("Contenu du message : " + msg.getContent());
            }

            return;
        }

        // Sinon on transfère au voisin droit
        Node rightNode = currentProtocol.getNode().getRightNeighbor();

        if (rightNode == null) {
            System.out.println("Erreur : voisin droit null au noeud " + currentId);
            return;
        }

        DHTProtocol rightProtocol = (DHTProtocol) rightNode.getProtocol(pid);
        int rightId = rightProtocol.getNode().getNodeId();

        System.out.println("FORWARD du noeud " + currentId + " vers le noeud " + rightId);

        EDSimulator.add(1, msg, rightNode, pid);
    }

    private boolean isResponsibleForKey(Node currentNode, int pid, int key) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        DHTNode currentDHTNode = currentProtocol.getNode();

        Node leftNode = currentDHTNode.getLeftNeighbor();
        if (leftNode == null) {
            return false;
        }

        DHTProtocol leftProtocol = (DHTProtocol) leftNode.getProtocol(pid);

        int leftId = leftProtocol.getNode().getNodeId();
        int currentId = currentDHTNode.getNodeId();

        if (leftId < currentId) {
            return key > leftId && key <= currentId;
        } else {
            return key > leftId || key <= currentId;
        }
    }

    private void replicateToNeighbors(Node currentNode, int pid, int key, String value) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);

        Node leftNode = currentProtocol.getNode().getLeftNeighbor();
        Node rightNode = currentProtocol.getNode().getRightNeighbor();

        DHTMessage leftReplica = new DHTMessage(MessageType.REPLICATE, currentNode, key, value);
        DHTMessage rightReplica = new DHTMessage(MessageType.REPLICATE, currentNode, key, value);

        if (leftNode != null && leftNode != currentNode) {
            EDSimulator.add(1, leftReplica, leftNode, pid);
        }

        if (rightNode != null && rightNode != currentNode) {
            EDSimulator.add(1, rightReplica, rightNode, pid);
        }
    }

    private void handlePutMessage(Node currentNode, int pid, DHTMessage msg) {
        int key = msg.getDataKey();
        String value = msg.getDataValue();

        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        int currentId = currentProtocol.getNode().getNodeId();

        System.out.println("PUT recu au noeud " + currentId + " pour la cle " + key);

        if (isResponsibleForKey(currentNode, pid, key)) {
            currentProtocol.getNode().putData(key, value);

            System.out.println("Le noeud " + currentId + " est responsable de la cle " + key);
            System.out.println("Donnee stockee sur le noeud responsable " + currentId);

            replicateToNeighbors(currentNode, pid, key, value);
        } else {
            Node rightNode = currentProtocol.getNode().getRightNeighbor();
            DHTProtocol rightProtocol = (DHTProtocol) rightNode.getProtocol(pid);

            System.out.println("FORWARD PUT de " + currentId + " vers " + rightProtocol.getNode().getNodeId());

            EDSimulator.add(1, msg, rightNode, pid);
        }
    }

    private void handleReplicateMessage(Node currentNode, int pid, DHTMessage msg) {
        int key = msg.getDataKey();
        String value = msg.getDataValue();

        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        int currentId = currentProtocol.getNode().getNodeId();

        currentProtocol.getNode().putData(key, value);

        System.out.println("Replica de la cle " + key + " stockee sur le noeud " + currentId);
    }

    private void handleGetMessage(Node currentNode, int pid, DHTMessage msg) {
        int key = msg.getDataKey();

        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        int currentId = currentProtocol.getNode().getNodeId();

        System.out.println("GET recu au noeud " + currentId + " pour la cle " + key);

        if (isResponsibleForKey(currentNode, pid, key)) {
            String value = currentProtocol.getNode().getData(key);

            System.out.println("Le noeud " + currentId + " est responsable de la cle " + key);
            System.out.println("Valeur trouvee = " + value);

            DHTMessage response = new DHTMessage(MessageType.GET_RESPONSE, currentNode, key, value);
            EDSimulator.add(1, response, msg.getSender(), pid);
        } else {
            Node rightNode = currentProtocol.getNode().getRightNeighbor();
            DHTProtocol rightProtocol = (DHTProtocol) rightNode.getProtocol(pid);

            System.out.println("FORWARD GET de " + currentId + " vers " + rightProtocol.getNode().getNodeId());

            EDSimulator.add(1, msg, rightNode, pid);
        }
    }


    private void handleGetResponse(Node currentNode, int pid, DHTMessage msg) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        int currentId = currentProtocol.getNode().getNodeId();

        System.out.println("GET_RESPONSE recu au noeud " + currentId
                + " | cle = " + msg.getDataKey()
                + " | valeur = " + msg.getDataValue());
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
