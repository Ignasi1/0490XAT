package servidor;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ServidorXatUI extends JFrame {

    private static final DateTimeFormatter FORMAT_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JTextArea areaLogs;
    private final JLabel estatServidor;
    private final JButton botoIniciar;
    private final JButton botoAturar;

    public ServidorXatUI() {
        setTitle("Servidor Xat - Swing");
        setSize(800, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        areaLogs = new JTextArea();
        areaLogs.setEditable(false);
        areaLogs.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        estatServidor = new JLabel("Aturat", SwingConstants.LEFT);
        botoIniciar = new JButton("Iniciar servidor");
        botoAturar = new JButton("Aturar servidor");
        botoAturar.setEnabled(false);

        construirInterficie();
        registrarEvents();
    }

    private void construirInterficie() {
        JPanel capcalera = new JPanel(new BorderLayout(8, 8));
        capcalera.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel accions = new JPanel();
        accions.add(botoIniciar);
        accions.add(botoAturar);

        capcalera.add(new JLabel("Estat servidor:"), BorderLayout.WEST);
        capcalera.add(estatServidor, BorderLayout.CENTER);
        capcalera.add(accions, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(areaLogs);
        scroll.setBorder(BorderFactory.createTitledBorder("Registre d'activitat"));

        setLayout(new BorderLayout());
        add(capcalera, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    private void registrarEvents() {
        botoIniciar.addActionListener(e -> {
            boolean iniciat = ServidorXat.iniciar(this::afegirLog);
            if (iniciat) {
                actualitzarEstat("Actiu al port " + ServidorXat.PORT);
                botoIniciar.setEnabled(false);
                botoAturar.setEnabled(true);
            }
        });

        botoAturar.addActionListener(e -> {
            ServidorXat.aturar();
            actualitzarEstat("Aturat");
            botoIniciar.setEnabled(true);
            botoAturar.setEnabled(false);
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                ServidorXat.aturar();
            }
        });
    }

    private void afegirLog(String missatge) {
        SwingUtilities.invokeLater(() -> {
            areaLogs.append("[" + LocalTime.now().format(FORMAT_HORA) + "] " + missatge + System.lineSeparator());
            areaLogs.setCaretPosition(areaLogs.getDocument().getLength());
        });
    }

    private void actualitzarEstat(String text) {
        estatServidor.setText(text);
    }
}