import peersim.config.Configuration;
import peersim.core.Control;
import peersim.core.Network;
import peersim.core.Node;
import peersim.edsim.EDSimulator;

/**
 * Controller pilotable depuis dht.cfg : tous les scénarios de test
 * (envois, leaves, puts, gets) sont configurables sans recompilation.
 *
 * Format des paramètres dans dht.cfg :
 *
 *   control.actions.send  = "1-3,0-2,3-1"
 *       => trois envois SEND : noeud 1->3, puis 0->2, puis 3->1
 *
 *   control.actions.leave = "1,4"
 *       => les noeuds aux index 1 et 4 quittent l'anneau
 *
 *   control.actions.put   = "5000:bonjour,1234:salut"
 *       => deux PUT : (key=5000, value="bonjour") et (key=1234, value="salut")
 *
 *   control.actions.get   = "5000,1234"
 *       => deux GET sur ces clés
 *
 * Chaque action est programmée à un instant croissant pour que les scénarios
 * s'enchaînent dans l'ordre voulu (SEND -> LEAVE -> PUT -> GET).
 */
public class DhtActionControl implements Control {

    private final int pid;
    private final String sendConfig;
    private final String leaveConfig;
    private final String putConfig;
    private final String getConfig;

    private boolean alreadyExecuted = false;

    /// Délais de programmation (en unités de temps PeerSim)
    private static final int T_SEND_START        = 180;
    private static final int T_SEND_SECOND_WAVE  = 450;
    private static final int T_PUT_START         = 650;
    private static final int T_LEAVE_START       = 800;
    private static final int T_GET_START         = 950;

    public DhtActionControl(String prefix) {
        this.pid = Configuration.getPid(prefix + ".protocol");
        this.sendConfig  = Configuration.getString(prefix + ".send",  "");
        this.leaveConfig = Configuration.getString(prefix + ".leave", "");
        this.putConfig   = Configuration.getString(prefix + ".put",   "");
        this.getConfig   = Configuration.getString(prefix + ".get",   "");
    }

    @Override
    public boolean execute() {
        if (alreadyExecuted) {
            return false;
        }
        alreadyExecuted = true;

        System.out.println("=== Programmation des scénarios DHT ===");

        scheduleSends();
        schedulePuts();
        scheduleLeaves();
        scheduleGets();

        return false;
    }

    // ====================================================================
    // SEND : "1-3,0-2,3-1" => trois envois entre noeuds (par index PeerSim)
    // ====================================================================
    private void scheduleSends() {
        if (sendConfig.isEmpty()) return;

        // Première vague : sert surtout à remplir les learnedLinks
        int time = T_SEND_START;
        for (String s : sendConfig.split(",")) {
            scheduleOneSend(s.trim(), time, 1);
            time += 2;
        }

        // Deuxième vague : réutilise les liens appris par la première vague
        time = T_SEND_SECOND_WAVE;
        for (String s : sendConfig.split(",")) {
            scheduleOneSend(s.trim(), time, 2);
            time += 2;
        }
    }
    private void scheduleOneSend(String s, int time, int wave) {
        String[] parts = s.trim().split("-");
        if (parts.length != 2) return;

        int senderIndex = Integer.parseInt(parts[0].trim());
        int destIndex   = Integer.parseInt(parts[1].trim());

        if (senderIndex < 0 || senderIndex >= Network.size()) return;
        if (destIndex < 0 || destIndex >= Network.size()) return;

        Node sender = Network.get(senderIndex);
        Node dest   = Network.get(destIndex);

        DHTMessage msg = new DHTMessage(
                MessageType.SEND,
                sender,
                dest,
                "Vague " + wave + " : Hello de " + senderIndex + " a " + destIndex
        );

        EDSimulator.add(time, msg, sender, pid);

        System.out.println("  SEND vague " + wave + " programmé à t=" + time
                + " : Node " + senderIndex + " -> Node " + destIndex);
    }

    // ====================================================================
    // LEAVE : "1,4" => les noeuds d'index 1 et 4 quittent
    // ====================================================================
    private void scheduleLeaves() {
        if (leaveConfig.isEmpty()) return;

        int time = T_LEAVE_START;
        for (String s : leaveConfig.split(",")) {
            int leaveIndex = Integer.parseInt(s.trim());
            if (leaveIndex < 0 || leaveIndex >= Network.size()) continue;

            Node leavingNode = Network.get(leaveIndex);
            DHTMessage leaveMsg = new DHTMessage(MessageType.LEAVE, leavingNode, leavingNode);
            EDSimulator.add(time, leaveMsg, leavingNode, pid);

            System.out.println("  LEAVE programmé à t=" + time + " : Node " + leaveIndex);
            time += 5;
        }
    }

    // ====================================================================
    // PUT : "5000:bonjour,1234:salut" => stockage de paires clé:valeur
    // L'initiateur du PUT est toujours le noeud index 0 (par convention).
    // ====================================================================
    private void schedulePuts() {
        if (putConfig.isEmpty() || Network.size() == 0) return;

        Node sourceNode = Network.get(0);
        int time = T_PUT_START;

        for (String s : putConfig.split(",")) {
            String[] parts = s.trim().split(":");
            if (parts.length != 2) continue;

            int key = Integer.parseInt(parts[0]);
            String value = parts[1];

            DHTMessage putMsg = new DHTMessage(MessageType.PUT, sourceNode, key, value);
            EDSimulator.add(time, putMsg, sourceNode, pid);

            System.out.println("  PUT programmé à t=" + time + " : key=" + key + " value=" + value);
            time += 5;
        }
    }

    // ====================================================================
    // GET : "5000,1234" => récupération de valeurs
    // L'initiateur du GET est toujours le noeud index 0 (par convention).
    // ====================================================================
    private void scheduleGets() {
        if (getConfig.isEmpty() || Network.size() == 0) return;

        Node sourceNode = Network.get(0);
        int time = T_GET_START;

        for (String s : getConfig.split(",")) {
            int key = Integer.parseInt(s.trim());

            DHTMessage getMsg = new DHTMessage(MessageType.GET, sourceNode, key, null);
            EDSimulator.add(time, getMsg, sourceNode, pid);

            System.out.println("  GET programmé à t=" + time + " : key=" + key);
            time += 5;
        }
    }
}