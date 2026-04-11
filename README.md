# DHT-avec-peersim
Compiler :
javac -cp ".;lib\peersim-1.0.5.jar;lib\djep-1.0.0.jar;lib\jep-2.3.0.jar" -d out src\*.java
Exécuter PeerSim :
java -cp ".;out;lib\peersim-1.0.5.jar;lib\djep-1.0.0.jar;lib\jep-2.3.0.jar" peersim.Simulator src\dht.cfg
