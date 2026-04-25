package client;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class ClientXat {

    static final String ADRECA_SERVIDOR = "localhost";
    static final int PORT = 12345;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String nomUsuari = JOptionPane.showInputDialog(
                    null,
                    "Introdueix el teu nom d'usuari:",
                    "Client Xat",
                    JOptionPane.QUESTION_MESSAGE);

            if (nomUsuari == null) {
                return;
            }

            nomUsuari = nomUsuari.trim();
            if (nomUsuari.isEmpty()) {
                nomUsuari = "Anonim";
            }

            ClientXatUI finestra = new ClientXatUI(nomUsuari, ADRECA_SERVIDOR, PORT);
            finestra.setVisible(true);
        });
    }
}