import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;

public class TmSim extends JFrame {
    private Cinta cinta;
    private Motor motor;
    private JPanel pnlCinta;
    private JLabel lblEst, lblRes;
    private JTextField txtEnt;
    private JButton btnPaso, btnAuto, btnReset;
    private JComboBox<String> cmbReg;
    private boolean corriendo;
    private Thread hiloAuto;

    public TmSim() {
        setTitle("Simulador Máquina de Turing");
        setSize(900, 650);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        motor = new Motor();
        corriendo = false;
        initUI();
    }

    private void initUI() {
        JPanel pnlTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        pnlTop.setBackground(new Color(240, 240, 245));
        pnlTop.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        pnlTop.add(new JLabel("Expresión Regular:"));
        String[] regs = {
                "(a|b)*abb",
                "0*1*",
                "(ab)*",
                "1(01)*0",
                "(a+b)*a(a+b)*",
                "a*b*",
                "(0|1)*00",
                "1*0*1*",
                "(ab)+",
                "(a|b)*a"
        };
        cmbReg = new JComboBox<>(regs);
        cmbReg.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                cargarReg();
            }
        });
        pnlTop.add(cmbReg);

        pnlTop.add(Box.createHorizontalStrut(20));
        pnlTop.add(new JLabel("Cadena de Entrada:"));
        txtEnt = new JTextField(15);
        txtEnt.setFont(new Font("Monospaced", Font.PLAIN, 14));
        pnlTop.add(txtEnt);

        pnlTop.add(Box.createHorizontalStrut(20));

        btnPaso = new JButton("▶ Paso");
        btnPaso.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                ejecutarPaso();
            }
        });
        pnlTop.add(btnPaso);

        btnAuto = new JButton("▶▶ Auto");
        btnAuto.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                ejecutarAuto();
            }
        });
        pnlTop.add(btnAuto);

        btnReset = new JButton("↺ Reset");
        btnReset.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                resetear();
            }
        });
        pnlTop.add(btnReset);

        add(pnlTop, BorderLayout.NORTH);

        JPanel pnlCentral = new JPanel(new BorderLayout());
        pnlCentral.setBorder(BorderFactory.createTitledBorder("Cinta de la Máquina de Turing"));

        pnlCinta = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                dibujarCinta(g);
            }
        };
        pnlCinta.setBackground(Color.WHITE);
        pnlCinta.setPreferredSize(new Dimension(850, 200));
        pnlCentral.add(pnlCinta, BorderLayout.CENTER);

        add(pnlCentral, BorderLayout.CENTER);

        JPanel pnlBot = new JPanel(new BorderLayout(5, 5));
        pnlBot.setBackground(new Color(240, 240, 245));
        pnlBot.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel pnlEstado = new JPanel(new GridLayout(2, 1, 5, 5));
        pnlEstado.setBackground(new Color(240, 240, 245));

        lblEst = new JLabel("Estado: q0 | Posición: 0", SwingConstants.CENTER);
        lblEst.setFont(new Font("Monospaced", Font.BOLD, 16));
        lblEst.setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
        lblEst.setOpaque(true);
        lblEst.setBackground(Color.WHITE);
        pnlEstado.add(lblEst);

        lblRes = new JLabel("Listo para iniciar", SwingConstants.CENTER);
        lblRes.setFont(new Font("Arial", Font.BOLD, 20));
        lblRes.setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
        lblRes.setOpaque(true);
        lblRes.setBackground(Color.WHITE);
        pnlEstado.add(lblRes);

        pnlBot.add(pnlEstado, BorderLayout.NORTH);

        JPanel pnlInfo = new JPanel(new BorderLayout());
        pnlInfo.setBorder(BorderFactory.createTitledBorder("Información"));
        JTextArea txtInfo = new JTextArea(6, 60);
        txtInfo.setEditable(false);
        txtInfo.setText(getInfo());
        txtInfo.setFont(new Font("Monospaced", Font.PLAIN, 11));
        txtInfo.setBackground(new Color(250, 250, 250));
        JScrollPane scroll = new JScrollPane(txtInfo);
        pnlInfo.add(scroll, BorderLayout.CENTER);
        pnlBot.add(pnlInfo, BorderLayout.CENTER);

        add(pnlBot, BorderLayout.SOUTH);

        cargarReg();
    }

    private void cargarReg() {
        String sel = (String) cmbReg.getSelectedItem();
        motor.cargar(sel);
        txtEnt.setText(motor.getEj());
        resetear();
    }

    private void resetear() {
        detenerAuto();
        String ent = txtEnt.getText();
        if (ent.isEmpty()) ent = "_";
        cinta = new Cinta(ent);
        motor.init(cinta);
        lblRes.setText("Listo para iniciar");
        lblRes.setForeground(Color.BLACK);
        lblRes.setBackground(Color.WHITE);
        actualizar();
    }

    private void ejecutarPaso() {
        if (corriendo) return;

        if (cinta == null) {
            resetear();
        }

        if (!motor.paso()) {
            mostrarRes();
        }
        actualizar();
    }

    private void ejecutarAuto() {
        if (corriendo) {
            detenerAuto();
        } else {
            iniciarAuto();
        }
    }

    private void iniciarAuto() {
        resetear();
        corriendo = true;
        btnAuto.setText("⏸ Parar");
        btnPaso.setEnabled(false);
        btnReset.setEnabled(false);

        hiloAuto = new Thread(new Runnable() {
            public void run() {
                try {
                    while (corriendo && motor.paso()) {
                        SwingUtilities.invokeLater(new Runnable() {
                            public void run() {
                                actualizar();
                            }
                        });
                        Thread.sleep(500);
                    }

                    SwingUtilities.invokeLater(new Runnable() {
                        public void run() {
                            mostrarRes();
                            detenerAuto();
                        }
                    });
                } catch (InterruptedException ex) {
                }
            }
        });
        hiloAuto.start();
    }

    private void detenerAuto() {
        corriendo = false;
        if (hiloAuto != null && hiloAuto.isAlive()) {
            hiloAuto.interrupt();
        }
        btnAuto.setText("▶▶ Auto");
        btnPaso.setEnabled(true);
        btnReset.setEnabled(true);
    }

    private void actualizar() {
        if (cinta == null) return;
        lblEst.setText("Estado: " + motor.getEst() + " | Posición: " + cinta.pos);
        pnlCinta.repaint();
    }

    private void mostrarRes() {
        boolean acept = motor.acepta();
        if (acept) {
            lblRes.setText("✓ CADENA ACEPTADA");
            lblRes.setForeground(new Color(0, 150, 0));
            lblRes.setBackground(new Color(200, 255, 200));
        } else {
            lblRes.setText("✗ CADENA RECHAZADA");
            lblRes.setForeground(new Color(200, 0, 0));
            lblRes.setBackground(new Color(255, 200, 200));
        }
    }

    private void dibujarCinta(Graphics g) {
        if (cinta == null) return;

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = pnlCinta.getWidth();
        int h = pnlCinta.getHeight();
        int celdaW = 50;
        int celdaH = 60;
        int y = h / 2 - celdaH / 2;

        int visible = w / celdaW + 2;
        int inicio = Math.max(0, cinta.pos - visible / 2);
        int fin = Math.min(cinta.datos.size(), inicio + visible);
        int x = w / 2 - celdaW / 2 - (cinta.pos - inicio) * celdaW;

        for (int i = inicio; i < fin; i++) {
            int xPos = x + (i - inicio) * celdaW;

            if (i == cinta.pos) {
                g2.setColor(new Color(255, 240, 180));
                g2.fillRect(xPos, y, celdaW, celdaH);
                g2.setColor(new Color(255, 150, 0));
                g2.setStroke(new BasicStroke(3));
            } else {
                g2.setColor(Color.WHITE);
                g2.fillRect(xPos, y, celdaW, celdaH);
                g2.setColor(new Color(100, 100, 100));
                g2.setStroke(new BasicStroke(1));
            }
            g2.drawRect(xPos, y, celdaW, celdaH);

            char c = cinta.datos.get(i);
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("Monospaced", Font.BOLD, 28));
            FontMetrics fm = g2.getFontMetrics();
            String s = String.valueOf(c);
            int tx = xPos + (celdaW - fm.stringWidth(s)) / 2;
            int ty = y + (celdaH + fm.getAscent()) / 2 - 5;
            g2.drawString(s, tx, ty);

            g2.setFont(new Font("Arial", Font.PLAIN, 10));
            g2.setColor(Color.GRAY);
            String idx = String.valueOf(i);
            int ix = xPos + (celdaW - g2.getFontMetrics().stringWidth(idx)) / 2;
            g2.drawString(idx, ix, y + celdaH + 15);
        }

        int xCab = w / 2 - 15;
        int[] xPts = {xCab, xCab + 30, xCab + 15};
        int[] yPts = {y - 25, y - 25, y - 8};
        g2.setColor(new Color(255, 50, 50));
        g2.fillPolygon(xPts, yPts, 3);
        g2.setColor(new Color(200, 0, 0));
        g2.setStroke(new BasicStroke(2));
        g2.drawPolygon(xPts, yPts, 3);
    }

    private String getInfo() {
        return "╔═══════════════════════════════════════════════════════════════════╗\n" +
                "║          SIMULADOR DE MÁQUINA DE TURING - Proyecto Teoría        ║\n" +
                "╚═══════════════════════════════════════════════════════════════════╝\n" +
                "Instrucciones:\n" +
                "  1. Seleccione una expresión regular del menú desplegable\n" +
                "  2. Ingrese una cadena de entrada o use el ejemplo proporcionado\n" +
                "  3. Use '▶ Paso' para ejecutar paso a paso\n" +
                "  4. Use '▶▶ Auto' para ejecución automática con animación\n" +
                "  5. El cabezal (▼) indica la posición actual en la cinta\n" +
                "  6. La celda activa se resalta en color naranja";
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception e) {
                }
                TmSim sim = new TmSim();
                sim.setLocationRelativeTo(null);
                sim.setVisible(true);
            }
        });
    }
}

class Cinta {
    ArrayList<Character> datos;
    int pos;

    public Cinta(String ent) {
        datos = new ArrayList<Character>();
        for (int i = 0; i < ent.length(); i++) {
            datos.add(ent.charAt(i));
        }
        if (datos.isEmpty()) {
            datos.add('_');
        }
        pos = 0;
    }

    public char leer() {
        if (pos >= 0 && pos < datos.size()) {
            return datos.get(pos);
        }
        return '_';
    }

    public void escribir(char c) {
        if (pos >= 0 && pos < datos.size()) {
            datos.set(pos, c);
        }
    }

    public void mover(char dir) {
        if (dir == 'R') {
            pos++;
            if (pos >= datos.size()) {
                datos.add('_');
            }
        } else if (dir == 'L') {
            pos--;
            if (pos < 0) {
                datos.add(0, '_');
                pos = 0;
            }
        }
    }
}

class Motor {
    private Map<String, Map<Character, Trans>> delta;
    private Cinta cinta;
    private String est;
    private Set<String> estF;
    private String ejemplo;

    public Motor() {
        delta = new HashMap<String, Map<Character, Trans>>();
        estF = new HashSet<String>();
    }

    public void cargar(String reg) {
        delta.clear();
        estF.clear();

        if (reg.equals("(a|b)*abb")) {
            cargarAbb();
            ejemplo = "aabb";
        } else if (reg.equals("0*1*")) {
            cargar01();
            ejemplo = "0001111";
        } else if (reg.equals("(ab)*")) {
            cargarAb();
            ejemplo = "ababab";
        } else if (reg.equals("1(01)*0")) {
            cargar101();
            ejemplo = "10";
        } else if (reg.equals("(a+b)*a(a+b)*")) {
            cargarA();
            ejemplo = "bbba";
        } else if (reg.equals("a*b*")) {
            cargarAB();
            ejemplo = "aaabbb";
        } else if (reg.equals("(0|1)*00")) {
            cargar00();
            ejemplo = "11100";
        } else if (reg.equals("1*0*1*")) {
            cargar101s();
            ejemplo = "111000111";
        } else if (reg.equals("(ab)+")) {
            cargarAbPlus();
            ejemplo = "abab";
        } else if (reg.equals("(a|b)*a")) {
            cargarEndA();
            ejemplo = "bbba";
        }
    }

    private void cargarAbb() {
        add("q0", 'a', "q1", 'a', 'R');
        add("q0", 'b', "q0", 'b', 'R');
        add("q1", 'a', "q1", 'a', 'R');
        add("q1", 'b', "q2", 'b', 'R');
        add("q2", 'a', "q1", 'a', 'R');
        add("q2", 'b', "q3", 'b', 'R');
        add("q3", 'a', "q1", 'a', 'R');
        add("q3", 'b', "q0", 'b', 'R');
        add("q3", '_', "qA", '_', 'S');
        estF.add("qA");
    }

    private void cargar01() {
        add("q0", '0', "q0", '0', 'R');
        add("q0", '1', "q1", '1', 'R');
        add("q0", '_', "qA", '_', 'S');
        add("q1", '1', "q1", '1', 'R');
        add("q1", '_', "qA", '_', 'S');
        estF.add("qA");
    }

    private void cargarAb() {
        add("q0", 'a', "q1", 'a', 'R');
        add("q0", '_', "qA", '_', 'S');
        add("q1", 'b', "q0", 'b', 'R');
        estF.add("qA");
    }

    private void cargar101() {
        add("q0", '1', "q1", '1', 'R');
        add("q1", '0', "q2", '0', 'R');
        add("q2", '1', "q1", '1', 'R');
        add("q2", '_', "qA", '_', 'S');
        estF.add("qA");
    }

    private void cargarA() {
        add("q0", 'a', "q1", 'X', 'R');
        add("q0", 'b', "q0", 'b', 'R');
        add("q1", 'a', "q1", 'a', 'R');
        add("q1", 'b', "q1", 'b', 'R');
        add("q1", '_', "qA", '_', 'S');
        estF.add("qA");
    }

    private void cargarAB() {
        add("q0", 'a', "q0", 'a', 'R');
        add("q0", 'b', "q1", 'b', 'R');
        add("q0", '_', "qA", '_', 'S');
        add("q1", 'b', "q1", 'b', 'R');
        add("q1", '_', "qA", '_', 'S');
        estF.add("qA");
    }

    private void cargar00() {
        add("q0", '0', "q1", '0', 'R');
        add("q0", '1', "q0", '1', 'R');
        add("q1", '0', "q2", '0', 'R');
        add("q1", '1', "q0", '1', 'R');
        add("q2", '0', "q1", '0', 'R');
        add("q2", '1', "q0", '1', 'R');
        add("q2", '_', "qA", '_', 'S');
        estF.add("qA");
    }

    private void cargar101s() {
        add("q0", '1', "q0", '1', 'R');
        add("q0", '0', "q1", '0', 'R');
        add("q0", '_', "qA", '_', 'S');
        add("q1", '0', "q1", '0', 'R');
        add("q1", '1', "q2", '1', 'R');
        add("q1", '_', "qA", '_', 'S');
        add("q2", '1', "q2", '1', 'R');
        add("q2", '_', "qA", '_', 'S');
        estF.add("qA");
    }

    private void cargarAbPlus() {
        add("q0", 'a', "q1", 'a', 'R');
        add("q1", 'b', "q2", 'b', 'R');
        add("q2", 'a', "q1", 'a', 'R');
        add("q2", '_', "qA", '_', 'S');
        estF.add("qA");
    }

    private void cargarEndA() {
        add("q0", 'a', "q1", 'a', 'R');
        add("q0", 'b', "q0", 'b', 'R');
        add("q1", 'a', "q1", 'a', 'R');
        add("q1", 'b', "q0", 'b', 'R');
        add("q1", '_', "qA", '_', 'S');
        estF.add("qA");
    }

    private void add(String e0, char s0, String e1, char s1, char dir) {
        if (!delta.containsKey(e0)) {
            delta.put(e0, new HashMap<Character, Trans>());
        }
        delta.get(e0).put(s0, new Trans(e1, s1, dir));
    }

    public void init(Cinta c) {
        this.cinta = c;
        est = "q0";
    }

    public boolean paso() {
        if (estF.contains(est)) {
            return false;
        }

        char sim = cinta.leer();

        if (!delta.containsKey(est) || !delta.get(est).containsKey(sim)) {
            est = "qR";
            return false;
        }

        Trans t = delta.get(est).get(sim);
        cinta.escribir(t.esc);
        cinta.mover(t.dir);
        est = t.est;

        return true;
    }

    public boolean acepta() {
        return estF.contains(est);
    }

    public String getEst() {
        return est;
    }

    public String getEj() {
        return ejemplo;
    }
}

class Trans {
    String est;
    char esc;
    char dir;

    public Trans(String e, char es, char d) {
        est = e;
        esc = es;
        dir = d;
    }
}