import peersim.core.Node;
import java.util.ArrayList;
import java.util.List;
/**
 * Représente un message échangé entre noeuds DHT via le simulateur PeerSim.
 *
 * Un message porte :
 *  - son TYPE (JOIN, SEND, PUT, GET, ...)
 *  - son SENDER : l'initiateur ORIGINAL du message (figé, jamais réécrit lors d'un forward)
 *  - sa cible : selon le type, c'est soit un noeud (JOIN, SEND) soit une clé (PUT, GET)
 *  - un compteur de HOPS : nombre de noeuds traversés (utile pour les statistiques)
 *
 * IMPORTANT : les champs sont 'final' (sauf hops) pour éviter qu'un noeud
 * intermédiaire ne modifie le sender ou la cible pendant le routage.
 * Ce détail nous évitera des bugs subtils à l'étape 4 (liens longs).
 */
public class DHTMessage {

    private final MessageType type;


    /** Initiateur ORIGINAL du message (jamais modifié, même après forward). */
    private final Node sender;

    /** Pour JOIN/SEND : noeud cible. Pour PUT/GET : peut être null. */
    private final Node targetNode;

    /** Texte libre (utilisé surtout pour SEND, optionnel ailleurs). */
    private final String content;

    /** Pour PUT/GET/REPLICATE/GET_RESPONSE : clé de la donnée. */
    private final Integer dataKey;

    /** Pour PUT/REPLICATE/GET_RESPONSE : valeur associée à la clé. */
    private final String dataValue;

    /** Compteur de hops, incrémenté à chaque forward. Le seul champ mutable. */
    private int hops;
    private final List<Node> knownNodes;
    // ====================================================================
    // Constructeurs : 3 formes selon le type de message
    // ====================================================================

    /**
     * Constructeur "noeud à noeud" (JOIN, LEAVE, SEND sans contenu).
     */
    public DHTMessage(MessageType type, Node sender, Node targetNode) {
        this(type, sender, targetNode, null, null, null);
    }

    /**
     * Constructeur "noeud à noeud avec contenu" (SEND avec un texte).
     */
    public DHTMessage(MessageType type, Node sender, Node targetNode, String content) {
        this(type, sender, targetNode, content, null, null);
    }

    /**
     * Constructeur "donnée" (PUT, GET, REPLICATE, GET_RESPONSE).
     * targetNode est null car la cible est implicite : le noeud responsable de la clé.
     */
    public DHTMessage(MessageType type, Node sender, Integer dataKey, String dataValue) {
        this(type, sender, null, null, dataKey, dataValue);
    }

    /** Constructeur privé "complet" pour factoriser. */
    private DHTMessage(MessageType type, Node sender, Node targetNode,
                       String content, Integer dataKey, String dataValue) {
        this.type = type;
        this.sender = sender;
        this.targetNode = targetNode;
        this.content = content;
        this.dataKey = dataKey;
        this.dataValue = dataValue;
        this.hops = 0;
        this.knownNodes = new ArrayList<>();
    }

    // === Getters ===

    public MessageType getType()    { return type; }
    public Node getSender()         { return sender; }
    public Node getTargetNode()     { return targetNode; }
    public String getContent()      { return content; }
    public Integer getDataKey()     { return dataKey; }
    public String getDataValue()    { return dataValue; }
    public int getHops()            { return hops; }

    /** Appelé à chaque forward dans DHTProtocol. */
    public void incrementHops() {
        this.hops++;
    }

    public List<Node> getKnownNodes() {
        return knownNodes;
    }

    public void addKnownNode(Node node) {
        if (node != null && !knownNodes.contains(node)) {
            knownNodes.add(node);
        }
    }

}