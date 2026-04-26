import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import peersim.config.Configuration;
import peersim.core.Control;
import peersim.core.Network;
import peersim.core.Node;
import peersim.edsim.EDSimulator;

/**
 * Initialise l'anneau DHT au démarrage de la simulation.
 *
 * Étapes :
 *  1. Attribuer un identifiant ALÉATOIRE et UNIQUE à chaque noeud (HashSet pour éviter doublons).
 *  2. Activer le premier noeud et le faire pointer sur lui-même (anneau à 1 noeud).
 *  3. Programmer un message JOIN pour chaque autre noeud, envoyé au premier.
 *
 * Pourquoi des IDs uniques ?
 * Si deux noeuds avaient le même ID, isBetween() deviendrait ambigu et
 * on aurait des bugs de routage très difficiles à diagnostiquer.
 *
 * Pourquoi envoyer les JOIN avec un délai croissant (i au lieu de 0) ?
 * Pour que les JOIN soient traités SÉQUENTIELLEMENT, sinon plusieurs noeuds
 * essaieraient de s'insérer en même temps et la cohérence de l'anneau serait
 * compromise.
 */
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

        // 1) Attribution d'IDs uniques à tous les noeuds
        Set<Integer> usedIds = new HashSet<>();

        for (int i = 0; i < Network.size(); i++) {
            Node currentNode = Network.get(i);
            DHTProtocol protocol = (DHTProtocol) currentNode.getProtocol(pid);

            int id;
            do {
                id = random.nextInt(10000);
            } while (usedIds.contains(id));
            usedIds.add(id);

            protocol.getNode().setNodeId(id);
            protocol.getNode().setActive(false);
            protocol.getNode().setLeftNeighbor(null);
            protocol.getNode().setRightNeighbor(null);
        }

        // 2) Activation du premier noeud (il est seul dans l'anneau au début)
        Node firstNode = Network.get(0);
        DHTProtocol firstProtocol = (DHTProtocol) firstNode.getProtocol(pid);

        firstProtocol.getNode().setActive(true);
        firstProtocol.getNode().setLeftNeighbor(firstNode);   // se pointe lui-même
        firstProtocol.getNode().setRightNeighbor(firstNode);  // se pointe lui-même

        System.out.println("=== Initialisation terminée ===");
        System.out.println("Premier noeud actif : id=" + firstProtocol.getNode().getNodeId());

        // 3) Programmation des JOIN, un par un avec un léger décalage temporel
        for (int i = 1; i < Network.size(); i++) {
            Node joiningNode = Network.get(i);
            DHTProtocol joiningProtocol = (DHTProtocol) joiningNode.getProtocol(pid);

            System.out.println("JOIN programmé pour noeud id=" + joiningProtocol.getNode().getNodeId());

            // Le sender et la cible du JOIN sont le noeud entrant lui-même.
            // Le message est ENVOYÉ au firstNode, qui s'occupera de le router
            // jusqu'à la bonne position dans l'anneau.
            DHTMessage msg = new DHTMessage(MessageType.JOIN, joiningNode, joiningNode);
            EDSimulator.add(1, msg, firstNode, pid);

        }

        return false;
    }
}