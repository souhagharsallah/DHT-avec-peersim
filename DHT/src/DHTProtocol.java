import peersim.core.Node;
import peersim.edsim.EDProtocol;
import peersim.edsim.EDSimulator;
import java.util.Map;
import java.util.HashMap;
/**
 * Protocole DHT event-driven sur PeerSim.
 *
 * C'est le CŒUR du système : tout passe par processEvent() qui dispatche
 * les messages reçus vers les handlers correspondants (JOIN, LEAVE, SEND, PUT, GET, ...).
 *
 * Principe fondamental :
 *   - Aucun noeud n'accède DIRECTEMENT à la mémoire d'un autre noeud.
 *   - Toute communication passe par EDSimulator.add(delay, message, destNode, pid)
 *     qui simule une transmission réseau.
 *
 * Les exceptions à ce principe (acceptables) :
 *   - Lecture pour le LOG/DEBUG seulement (afficher l'ID d'un voisin pour les traces).
 *   - L'observateur (DHTObserver) qui a une vue globale par essence.
 *
 * Statistiques globales :
 *   - totalHops + deliveredMessages permettent de calculer le nombre moyen
 *     de hops par message livré. Très utile pour comparer avec/sans liens longs (étape 4).
 */
public class DHTProtocol implements EDProtocol {

    private final DHTNode node;
    private final String prefix;

    // === Statistiques globales (partagées entre TOUS les noeuds) ===
    /** Somme totale des hops de tous les messages SEND livrés. */
    public static int totalHops = 0;
    /** Nombre de messages SEND livrés avec succès. */
    public static int deliveredMessages = 0;
    private static final int ID_SPACE = 10000;

    public DHTProtocol(String prefix) {
        this.node = new DHTNode(-1);
        this.prefix = prefix;
    }

    public DHTNode getNode() {
        return node;
    }

    // ====================================================================
    // POINT D'ENTRÉE : appelé par PeerSim quand un message arrive sur ce noeud
    // ====================================================================
    @Override
    public void processEvent(Node currentNode, int pid, Object event) {
        if (!(event instanceof DHTMessage)) {
            return;
        }

        DHTMessage msg = (DHTMessage) event;

        switch (msg.getType()) {
            case JOIN:          handleJoinMessage(currentNode, pid, msg); break;
            case LEAVE:         handleLeaveMessage(currentNode, pid, msg); break;
            case SEND:          handleSendMessage(currentNode, pid, msg); break;
            case PUT:           handlePutMessage(currentNode, pid, msg); break;
            case GET:           handleGetMessage(currentNode, pid, msg); break;
            case GET_RESPONSE:  handleGetResponse(currentNode, pid, msg); break;
            case REPLICATE:     handleReplicateMessage(currentNode, pid, msg); break;
            case PROCESS_JOIN:
                handleProcessJoinMessage(currentNode, pid, msg);
                break;
            default: break;
        }
    }

    // ====================================================================
    // ÉTAPE 1 : JOIN
    // ====================================================================
    private void handleJoinMessage(Node currentNode, int pid, DHTMessage msg) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        DHTNode currentDHTNode = currentProtocol.getNode();
        int currentId = currentDHTNode.getNodeId();

        currentDHTNode.enqueueJoin(msg);

        System.out.println("JOIN mis en file sur le noeud " + currentId
                + " | taille file=" + currentDHTNode.getJoinQueue().size());

        if (!currentDHTNode.isJoinBusy()) {
            currentDHTNode.setJoinBusy(true);

            DHTMessage nextJoin = currentDHTNode.dequeueJoin();
            DHTMessage processMsg = new DHTMessage(
                    MessageType.PROCESS_JOIN,
                    nextJoin.getSender(),
                    nextJoin.getTargetNode()
            );

            EDSimulator.add(1, processMsg, currentNode, pid);
        }
    }

    private void handleProcessJoinMessage(Node currentNode, int pid, DHTMessage msg) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        DHTNode currentDHTNode = currentProtocol.getNode();

        Node joiningNode = msg.getTargetNode();
        DHTProtocol joiningProtocol = (DHTProtocol) joiningNode.getProtocol(pid);

        int currentId = currentDHTNode.getNodeId();
        int joiningId = joiningProtocol.getNode().getNodeId();

        try {
            if (joiningProtocol.getNode().isActive()) {
                System.out.println("JOIN ignoré : noeud " + joiningId + " déjà actif.");
                return;
            }

            if (joiningNode == currentNode) {
                System.out.println("JOIN ignoré : noeud essaie de se rejoindre lui-même.");
                return;
            }

            Node rightNode = currentDHTNode.getRightNeighbor();

            if (rightNode == null) {
                System.out.println("JOIN impossible : voisin droit null pour " + currentId);
                return;
            }

            if (rightNode == currentNode) {
                insertBetween(currentNode, joiningNode, currentNode, pid);
                System.out.println("JOIN : noeud " + joiningId + " inséré (anneau à 2 noeuds maintenant)");
                return;
            }

            DHTProtocol rightProtocol = (DHTProtocol) rightNode.getProtocol(pid);
            int rightId = rightProtocol.getNode().getNodeId();

            if (isBetween(joiningId, currentId, rightId)) {
                insertBetween(currentNode, joiningNode, rightNode, pid);
                System.out.println("JOIN : noeud " + joiningId + " inséré entre " + currentId + " et " + rightId);
            } else {
                System.out.println("JOIN forward : " + currentId + " -> " + rightId
                        + " pour insérer " + joiningId);

                DHTMessage forwardedJoin = new DHTMessage(
                        MessageType.JOIN,
                        msg.getSender(),
                        msg.getTargetNode()
                );

                EDSimulator.add(1, forwardedJoin, rightNode, pid);
            }

        } finally {
            if (currentDHTNode.hasPendingJoin()) {
                DHTMessage nextJoin = currentDHTNode.dequeueJoin();

                DHTMessage processMsg = new DHTMessage(
                        MessageType.PROCESS_JOIN,
                        nextJoin.getSender(),
                        nextJoin.getTargetNode()
                );

                System.out.println("JOIN suivant lancé depuis la file du noeud " + currentId
                        + " | reste=" + currentDHTNode.getJoinQueue().size());

                EDSimulator.add(1, processMsg, currentNode, pid);
            } else {
                currentDHTNode.setJoinBusy(false);
                System.out.println("JOIN file vide : noeud " + currentId + " libéré");
            }
        }
    }

    /**
     * Effectue le triple "rebranchement" pour insérer newNode entre leftNode et rightNode.
     * C'est l'opération atomique fondamentale d'un anneau doublement chaîné.
     */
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

    /**
     * Vérifie si newId se situe entre currentId et rightId dans le sens horaire de l'anneau.
     * Le cas tricky : quand currentId > rightId (on "wrap around" sur l'extrémité de l'anneau).
     */
    private boolean isBetween(int newId, int currentId, int rightId) {
        if (currentId < rightId) {
            // Cas normal : intervalle simple
            return newId > currentId && newId < rightId;
        } else {
            // Cas wrap-around (ex: currentId=9000, rightId=200 dans un anneau)
            return newId > currentId || newId < rightId;
        }
    }

    // ====================================================================
    // ÉTAPE 1 : LEAVE
    // ====================================================================
    private void handleLeaveMessage(Node currentNode, int pid, DHTMessage msg) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        int currentId = currentProtocol.getNode().getNodeId();

        Node leftNode = currentProtocol.getNode().getLeftNeighbor();
        Node rightNode = currentProtocol.getNode().getRightNeighbor();

        if (leftNode == null || rightNode == null) {
            System.out.println("LEAVE impossible pour " + currentId + " : voisins null");
            return;
        }

        // Cas spécial : le noeud était seul dans l'anneau
        if (leftNode == currentNode && rightNode == currentNode) {
            currentProtocol.getNode().setLeftNeighbor(null);
            currentProtocol.getNode().setRightNeighbor(null);
            currentProtocol.getNode().setActive(false);
            currentProtocol.getNode().getDataStore().clear();

            System.out.println("LEAVE : noeud " + currentId + " (seul dans l'anneau) est parti.");
            return;
        }

        // On fait une copie des données AVANT de modifier/vider le noeud
        Map<Integer, String> dataToRepair = new HashMap<>(currentProtocol.getNode().getDataStore());

        // Cas général : rebrancher gauche <-> droite par-dessus le noeud partant
        DHTProtocol leftProtocol = (DHTProtocol) leftNode.getProtocol(pid);
        DHTProtocol rightProtocol = (DHTProtocol) rightNode.getProtocol(pid);

        leftProtocol.getNode().setRightNeighbor(rightNode);
        rightProtocol.getNode().setLeftNeighbor(leftNode);

        System.out.println("LEAVE : noeud " + currentId + " supprimé de l'anneau.");
        System.out.println("Réparation des réplicas après départ du noeud " + currentId);

        // Réinjecter toutes les données du noeud partant dans l'anneau
        for (Map.Entry<Integer, String> entry : dataToRepair.entrySet()) {
            int key = entry.getKey();
            String value = entry.getValue();

            DHTMessage repairPut = new DHTMessage(MessageType.PUT, rightNode, key, value);
            EDSimulator.add(1, repairPut, rightNode, pid);

            System.out.println("  -> réparation : clé " + key
                    + " réinjectée dans l'anneau depuis le voisin droit");
        }

        // Désactivation complète du noeud partant
        currentProtocol.getNode().setLeftNeighbor(null);
        currentProtocol.getNode().setRightNeighbor(null);
        currentProtocol.getNode().setActive(false);
        currentProtocol.getNode().getDataStore().clear();
    }

    // ====================================================================
    // ÉTAPE 2 : SEND (routage générique de messages noeud-à-noeud)
    // ====================================================================
    private void handleSendMessage(Node currentNode, int pid, DHTMessage msg) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        int currentId = currentProtocol.getNode().getNodeId();

        learnFromMessage(currentNode, pid, msg);

        Node targetNode = msg.getTargetNode();
        if (targetNode == null) {
            System.out.println("SEND erreur : targetNode null.");
            return;
        }

        DHTProtocol targetProtocol = (DHTProtocol) targetNode.getProtocol(pid);
        int targetId = targetProtocol.getNode().getNodeId();

        // Vérifs : le noeud courant et la cible doivent être actifs
        if (!currentProtocol.getNode().isActive()) {
            System.out.println("SEND ignoré : noeud courant " + currentId + " inactif.");
            return;
        }
        if (!targetProtocol.getNode().isActive()) {
            System.out.println("SEND ignoré : destination " + targetId + " inactive.");
            return;
        }

        // Cas 1 : on est arrivé à destination => DELIVER
        if (currentNode == targetNode) {
            deliveredMessages++;
            totalHops += msg.getHops();
            double avg = (double) totalHops / deliveredMessages;

            System.out.println("DELIVER au noeud " + currentId
                    + " | hops=" + msg.getHops()
                    + " | moyenne globale=" + String.format("%.2f", avg));

            if (msg.getContent() != null) {
                System.out.println("  Contenu : " + msg.getContent());
            }
            return;
        }

        // Cas 2 : forward au voisin droit
        Node nextNode = chooseNextHopWithLearnedLinks(currentNode, targetNode, pid);

        if (nextNode == null) {
            System.out.println("SEND erreur : aucun prochain saut disponible au noeud " + currentId);
            return;
        }

        DHTProtocol nextProtocol = (DHTProtocol) nextNode.getProtocol(pid);
        int nextId = nextProtocol.getNode().getNodeId();

        System.out.println("FORWARD SEND ADVANCED : " + currentId + " -> " + nextId
                + " (cible=" + targetId
                + ", hops=" + msg.getHops()
                + ", learnedLinks=" + currentProtocol.getNode().getLearnedLinks().size()
                + ")");

        msg.incrementHops();
        EDSimulator.add(1, msg, nextNode, pid);
    }

    // ====================================================================
    // ÉTAPE 3 : PUT (stockage avec réplication degré 3)
    // ====================================================================

    /**
     * Le noeud courant est-il responsable de cette clé ?
     * Règle : un noeud est responsable des clés qui sont entre (leftId, currentId].
     * Autrement dit, on est responsable de la "tranche" qui se termine sur notre ID.
     */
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

        // Cas spécial anneau à 1 noeud : on est responsable de tout
        if (leftNode == currentNode) {
            return true;
        }

        if (leftId < currentId) {
            return key > leftId && key <= currentId;
        } else {
            // Wrap-around
            return key > leftId || key <= currentId;
        }
    }

    private void handlePutMessage(Node currentNode, int pid, DHTMessage msg) {
        int key = msg.getDataKey();
        String value = msg.getDataValue();

        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        int currentId = currentProtocol.getNode().getNodeId();

        learnFromMessage(currentNode, pid, msg);

        if (!currentProtocol.getNode().isActive()) {
            System.out.println("PUT ignoré : noeud courant " + currentId + " inactif.");
            return;
        }
        System.out.println("PUT reçu au noeud " + currentId + " pour la clé " + key);

        if (isResponsibleForKey(currentNode, pid, key)) {
            // Je suis responsable : je stocke localement + je demande aux voisins de répliquer
            currentProtocol.getNode().putData(key, value);
            System.out.println("  -> noeud " + currentId + " RESPONSABLE de la clé " + key + ", stockée.");

            replicateToNeighbors(currentNode, pid, key, value);
        } else {
            // Je ne suis pas responsable : je forward vers le voisin droit
            Node rightNode = currentProtocol.getNode().getRightNeighbor();

            if (rightNode == null) {
                System.out.println("PUT erreur : voisin droit null au noeud " + currentId);
                return;
            }

            DHTProtocol rightProtocol = (DHTProtocol) rightNode.getProtocol(pid);

            System.out.println("  -> FORWARD PUT de " + currentId + " vers " + rightProtocol.getNode().getNodeId());
            msg.incrementHops();
            EDSimulator.add(1, msg, rightNode, pid);
        }
    }

    /**
     * Demande aux 2 voisins immédiats de stocker une réplique (degré de réplication = 3 :
     * responsable + voisin gauche + voisin droit).
     *
     * IMPORTANT : on PASSE PAR DES MESSAGES (REPLICATE), on n'écrit PAS directement
     * dans la mémoire des voisins. C'est ce qui rend la solution conforme au modèle
     * event-driven de PeerSim.
     */
    private void replicateToNeighbors(Node currentNode, int pid, int key, String value) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);

        Node leftNode = currentProtocol.getNode().getLeftNeighbor();
        Node rightNode = currentProtocol.getNode().getRightNeighbor();

        if (leftNode != null && leftNode != currentNode) {
            DHTMessage leftReplica = new DHTMessage(MessageType.REPLICATE, currentNode, key, value);
            EDSimulator.add(1, leftReplica, leftNode, pid);
        }
        if (rightNode != null && rightNode != currentNode) {
            DHTMessage rightReplica = new DHTMessage(MessageType.REPLICATE, currentNode, key, value);
            EDSimulator.add(1, rightReplica, rightNode, pid);
        }
    }

    private void handleReplicateMessage(Node currentNode, int pid, DHTMessage msg) {
        int key = msg.getDataKey();
        String value = msg.getDataValue();

        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        int currentId = currentProtocol.getNode().getNodeId();

        currentProtocol.getNode().putData(key, value);
        System.out.println("REPLICATE : réplique de la clé " + key + " stockée sur le noeud " + currentId);
    }

    // ====================================================================
    // ÉTAPE 3 : GET
    // ====================================================================
    private void handleGetMessage(Node currentNode, int pid, DHTMessage msg) {
        int key = msg.getDataKey();

        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        int currentId = currentProtocol.getNode().getNodeId();

        learnFromMessage(currentNode, pid, msg);

        if (!currentProtocol.getNode().isActive()) {
            System.out.println("GET ignoré : noeud courant " + currentId + " inactif.");
            return;
        }
        System.out.println("GET reçu au noeud " + currentId + " pour la clé " + key);

        if (isResponsibleForKey(currentNode, pid, key)) {
            String value = currentProtocol.getNode().getData(key);
            System.out.println("  -> noeud " + currentId + " RESPONSABLE, valeur=" + value
                    + " | GET a parcouru " + msg.getHops() + " hops jusqu'ici");

            // On envoie une réponse au sender ORIGINAL (figé dans msg.getSender()).
            // IMPORTANT : on transmet les hops du GET dans la réponse en initialisant
            // le compteur de la réponse à la valeur actuelle. Comme ça l'initiateur
            // saura combien de hops aura coûté toute l'opération (GET + REPLY).
            DHTMessage response = new DHTMessage(MessageType.GET_RESPONSE, currentNode, key, value);
            // On synchronise les hops de la réponse avec ceux du GET d'origine
            for (int i = 0; i < msg.getHops(); i++) {
                response.incrementHops();
            }
            EDSimulator.add(1, response, msg.getSender(), pid);
        } else {
            Node rightNode = currentProtocol.getNode().getRightNeighbor();

            if (rightNode == null) {
                System.out.println("GET erreur : voisin droit null au noeud " + currentId);
                return;
            }

            DHTProtocol rightProtocol = (DHTProtocol) rightNode.getProtocol(pid);

            System.out.println("  -> FORWARD GET de " + currentId + " vers " + rightProtocol.getNode().getNodeId());
            msg.incrementHops();
            EDSimulator.add(1, msg, rightNode, pid);
        }
    }

    private void handleGetResponse(Node currentNode, int pid, DHTMessage msg) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        int currentId = currentProtocol.getNode().getNodeId();

        // À ce stade, msg.getHops() contient :
        //   (hops du GET aller) + (hops du GET_RESPONSE retour)
        // car on a initialisé la réponse avec les hops du GET et incrémenté à chaque forward.
        System.out.println("GET_RESPONSE reçu au noeud " + currentId
                + " | clé=" + msg.getDataKey()
                + " | valeur=" + msg.getDataValue()
                + " | hops totaux (aller+retour)=" + msg.getHops());
    }

    private void learnFromMessage(Node currentNode, int pid, DHTMessage msg) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        DHTNode currentDHTNode = currentProtocol.getNode();

        if (!currentDHTNode.isActive()) {
            return;
        }

        // Apprendre le sender original du message
        Node sender = msg.getSender();
        if (sender != null && sender != currentNode) {
            DHTProtocol senderProtocol = (DHTProtocol) sender.getProtocol(pid);

            if (senderProtocol.getNode().isActive()) {
                int senderId = senderProtocol.getNode().getNodeId();
                currentDHTNode.addLearnedLink(senderId, sender);
            }
        }

        // Apprendre tous les nœuds déjà transportés par le message
        for (Node knownNode : msg.getKnownNodes()) {
            if (knownNode == null || knownNode == currentNode) {
                continue;
            }

            DHTProtocol knownProtocol = (DHTProtocol) knownNode.getProtocol(pid);

            if (knownProtocol.getNode().isActive()) {
                int knownId = knownProtocol.getNode().getNodeId();
                currentDHTNode.addLearnedLink(knownId, knownNode);
            }
        }


        // Ajouter le nœud courant au message pour les prochains nœuds
        msg.addKnownNode(currentNode);
        Node left = currentDHTNode.getLeftNeighbor();
        Node right = currentDHTNode.getRightNeighbor();

        if (left != null) {
            msg.addKnownNode(left);
        }

        if (right != null) {
            msg.addKnownNode(right);
        }
    }
    private int clockwiseDistance(int fromId, int toId) {
        if (toId >= fromId) {
            return toId - fromId;
        }
        return ID_SPACE - fromId + toId;
    }

    private boolean isForwardProgress(int currentId, int candidateId, int targetId) {
        int distCurrentToTarget = clockwiseDistance(currentId, targetId);
        int distCurrentToCandidate = clockwiseDistance(currentId, candidateId);

        return distCurrentToCandidate > 0 && distCurrentToCandidate <= distCurrentToTarget;
    }
    private Node chooseNextHopWithLearnedLinks(Node currentNode, Node targetNode, int pid) {
        DHTProtocol currentProtocol = (DHTProtocol) currentNode.getProtocol(pid);
        DHTNode currentDHTNode = currentProtocol.getNode();

        DHTProtocol targetProtocol = (DHTProtocol) targetNode.getProtocol(pid);
        int targetId = targetProtocol.getNode().getNodeId();
        int currentId = currentDHTNode.getNodeId();

        Node bestNode = currentDHTNode.getRightNeighbor();

        if (bestNode == null) {
            return null;
        }

        DHTProtocol bestProtocol = (DHTProtocol) bestNode.getProtocol(pid);
        int bestId = bestProtocol.getNode().getNodeId();
        int bestDistance = clockwiseDistance(bestId, targetId);

        for (Node candidate : currentDHTNode.getLearnedLinks().values()) {
            if (candidate == null || candidate == currentNode) {
                continue;
            }

            DHTProtocol candidateProtocol = (DHTProtocol) candidate.getProtocol(pid);

            if (!candidateProtocol.getNode().isActive()) {
                continue;
            }

            int candidateId = candidateProtocol.getNode().getNodeId();

            if (!isForwardProgress(currentId, candidateId, targetId)) {
                continue;
            }

            int candidateDistance = clockwiseDistance(candidateId, targetId);

            if (candidateDistance < bestDistance) {
                bestDistance = candidateDistance;
                bestNode = candidate;
            }
        }

        return bestNode;
    }
    // ====================================================================
    // CLONE : appelé par PeerSim au démarrage pour dupliquer le protocole
    // sur chaque noeud du réseau.
    //
    // On retourne un objet VIERGE (pas de copie d'état) car au moment du clone
    // aucun état pertinent n'est encore initialisé. C'est l'Initializer qui
    // fera le vrai setup ensuite.
    // ====================================================================
    @Override
    public Object clone() {
        return new DHTProtocol(this.prefix);
    }
}