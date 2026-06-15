// Mohammad Riaz & Raahim Asad

import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Synthesizer;
import javax.sound.midi.MidiChannel;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.HashMap;
import java.util.Map;

public class PianoWindow extends JFrame implements KeyListener {

    private MidiChannel midiChannel;
    private final Map<Integer, Integer> keyCodeToIdMap = new HashMap<>();

    private final int[] midiNoteOffsets = new int[13];
    private final String[] noteNames = new String[13];
    private final String[] keyLabels = new String[13];
    private final boolean[] isKeyActive = new boolean[13];

    private boolean isSustainActive = false;
    private final boolean[] sustainedNotes = new boolean[13];
    private int currentProgramIndex = 0;
    private final int[] instrumentPrograms = {0, 1, 4, 19};
    private final String[] instrumentNames = {"GRAND PIANO // MK-1", "BRIGHT PIANO // STRATOS", "RHODES ELEC // NEON", "CHURCH ORGAN // VOID"};

    private int octaveShift = 0;

    private Thread autoplayThread = null;
    private volatile boolean isAutoplayRunning = false;
    private String activeSongName = "NONE";

    private PianoPanel pianoPanel;

    public PianoWindow() {
        try {
            Synthesizer synth = MidiSystem.getSynthesizer();
            synth.open();
            midiChannel = synth.getChannels()[0];
            midiChannel.programChange(instrumentPrograms[currentProgramIndex]);
        } catch (MidiUnavailableException e) {
            System.err.println("MIDI Engine failed to load.");
            System.exit(1);
        }

        midiNoteOffsets[0] = 57; noteNames[0] = "A";  keyLabels[0] = "CAPS";
        midiNoteOffsets[1] = 59; noteNames[1] = "B";  keyLabels[1] = "A";
        midiNoteOffsets[2] = 60; noteNames[2] = "C";  keyLabels[2] = "S";
        midiNoteOffsets[3] = 62; noteNames[3] = "D";  keyLabels[3] = "D";
        midiNoteOffsets[4] = 64; noteNames[4] = "E";  keyLabels[4] = "F";
        midiNoteOffsets[5] = 65; noteNames[5] = "F";  keyLabels[5] = "G";
        midiNoteOffsets[6] = 67; noteNames[6] = "G";  keyLabels[6] = "H";
        midiNoteOffsets[7] = 69; noteNames[7] = "A";  keyLabels[7] = "J";
        midiNoteOffsets[8] = 71; noteNames[8] = "B";  keyLabels[8] = "K";
        midiNoteOffsets[9] = 72; noteNames[9] = "C";  keyLabels[9] = "L";
        midiNoteOffsets[10] = 74; noteNames[10] = "D"; keyLabels[10] = ";";
        midiNoteOffsets[11] = 76; noteNames[11] = "E"; keyLabels[11] = "'";
        midiNoteOffsets[12] = 77; noteNames[12] = "F"; keyLabels[12] = "ENTER";

        keyCodeToIdMap.put(KeyEvent.VK_CAPS_LOCK, 0);
        keyCodeToIdMap.put(KeyEvent.VK_A, 1);
        keyCodeToIdMap.put(KeyEvent.VK_S, 2);
        keyCodeToIdMap.put(KeyEvent.VK_D, 3);
        keyCodeToIdMap.put(KeyEvent.VK_F, 4);
        keyCodeToIdMap.put(KeyEvent.VK_G, 5);
        keyCodeToIdMap.put(KeyEvent.VK_H, 6);
        keyCodeToIdMap.put(KeyEvent.VK_J, 7);
        keyCodeToIdMap.put(KeyEvent.VK_K, 8);
        keyCodeToIdMap.put(KeyEvent.VK_L, 9);
        keyCodeToIdMap.put(KeyEvent.VK_SEMICOLON, 10);
        keyCodeToIdMap.put(KeyEvent.VK_QUOTE, 11);
        keyCodeToIdMap.put(KeyEvent.VK_ENTER, 12);

        setTitle("QUANTUM SYNTHESIZER MATRIX");
        setSize(1000, 480);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        pianoPanel = new PianoPanel();
        add(pianoPanel, BorderLayout.CENTER);

        addKeyListener(this);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int keyCode = e.getKeyCode();

        if (keyCode == KeyEvent.VK_1) { startAutoplay(1); return; }
        if (keyCode == KeyEvent.VK_2) { startAutoplay(2); return; }
        if (keyCode == KeyEvent.VK_3) { startAutoplay(3); return; }
        if (keyCode == KeyEvent.VK_4) { startAutoplay(4); return; }
        if (keyCode == KeyEvent.VK_5) { startAutoplay(5); return; }
        if (keyCode == KeyEvent.VK_0) { stopAutoplay(); return; }

        if (keyCode == KeyEvent.VK_UP) {
            currentProgramIndex = (currentProgramIndex + 1) % instrumentPrograms.length;
            midiChannel.programChange(instrumentPrograms[currentProgramIndex]);
            pianoPanel.repaint();
            return;
        }
        if (keyCode == KeyEvent.VK_DOWN) {
            currentProgramIndex = (currentProgramIndex - 1 + instrumentPrograms.length) % instrumentPrograms.length;
            midiChannel.programChange(instrumentPrograms[currentProgramIndex]);
            pianoPanel.repaint();
            return;
        }

        if (keyCode == KeyEvent.VK_LEFT) {
            if (octaveShift > -24) {
                for(int i=0; i<13; i++) midiChannel.noteOff(midiNoteOffsets[i] + octaveShift);
                octaveShift -= 12;
                pianoPanel.repaint();
            }
            return;
        }
        if (keyCode == KeyEvent.VK_RIGHT) {
            if (octaveShift < 24) {
                for(int i=0; i<13; i++) midiChannel.noteOff(midiNoteOffsets[i] + octaveShift);
                octaveShift += 12;
                pianoPanel.repaint();
            }
            return;
        }

        if (keyCode == KeyEvent.VK_SPACE) {
            isSustainActive = true;
            pianoPanel.repaint();
            return;
        }

        if (keyCodeToIdMap.containsKey(keyCode)) {
            int id = keyCodeToIdMap.get(keyCode);
            if (!isKeyActive[id]) {
                isKeyActive[id] = true;
                sustainedNotes[id] = false;
                midiChannel.noteOn(midiNoteOffsets[id] + octaveShift, 105);
                pianoPanel.repaint();
            }
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int keyCode = e.getKeyCode();

        if (keyCode == KeyEvent.VK_SPACE) {
            isSustainActive = false;
            for (int i = 0; i < 13; i++) {
                if (sustainedNotes[i] && !isKeyActive[i]) {
                    midiChannel.noteOff(midiNoteOffsets[i] + octaveShift);
                    sustainedNotes[i] = false;
                }
            }
            pianoPanel.repaint();
            return;
        }

        if (keyCodeToIdMap.containsKey(keyCode)) {
            int id = keyCodeToIdMap.get(keyCode);
            isKeyActive[id] = false;

            if (isSustainActive) {
                sustainedNotes[id] = true;
            } else {
                midiChannel.noteOff(midiNoteOffsets[id] + octaveShift);
            }
            pianoPanel.repaint();
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    private void stopAutoplay() {
        isAutoplayRunning = false;
        if (autoplayThread != null) {
            autoplayThread.interrupt();
        }
        for (int i = 0; i < 13; i++) {
            isKeyActive[i] = false;
            midiChannel.noteOff(midiNoteOffsets[i] + octaveShift);
        }
        for (int note = 0; note < 127; note++) {
            midiChannel.noteOff(note);
        }
        activeSongName = "NONE";
        pianoPanel.repaint();
    }

    private void startAutoplay(int songNumber) {
        stopAutoplay();

        int[] midiSequence;
        int[] durations;

        if (songNumber == 1) {
            activeSongName = "TWINKLE TWINKLE LITTLE STAR";
            int[] baseSequence = new int[]{2, 2, 6, 6, 7, 7, 6, 5, 5, 4, 4, 3, 3, 2};
            midiSequence = new int[baseSequence.length];
            for(int i=0; i<baseSequence.length; i++) midiSequence[i] = midiNoteOffsets[baseSequence[i]];
            durations = new int[]{400, 400, 400, 400, 400, 400, 800, 400, 400, 400, 400, 400, 400, 800};
        } else if (songNumber == 2) {
            activeSongName = "MARY HAD A LITTLE LAMB";
            int[] baseSequence = new int[]{4, 3, 2, 3, 4, 4, 4, 3, 3, 3, 4, 6, 6};
            midiSequence = new int[baseSequence.length];
            for(int i=0; i<baseSequence.length; i++) midiSequence[i] = midiNoteOffsets[baseSequence[i]];
            durations = new int[]{400, 400, 400, 400, 400, 400, 800, 400, 400, 800, 400, 400, 800};
        } else if (songNumber == 3) {
            activeSongName = "AU CLAIR DE LA LUNE";
            int[] baseSequence = new int[]{2, 2, 2, 3, 4, 3, 2, 4, 3, 3, 2};
            midiSequence = new int[baseSequence.length];
            for(int i=0; i<baseSequence.length; i++) midiSequence[i] = midiNoteOffsets[baseSequence[i]];
            durations = new int[]{400, 400, 400, 400, 800, 800, 400, 400, 400, 400, 900};
        } else if (songNumber == 4) {
            activeSongName = "FUR ELISE // BEETHOVEN";
            midiSequence = new int[]{76, 75, 76, 75, 76, 71, 74, 72, 69,  60, 64, 69, 71,  64, 68, 71, 72};
            durations = new int[]{250, 250, 250, 250, 250, 250, 250, 250, 500,  250, 250, 250, 500,  250, 250, 250, 500};
        } else {
            activeSongName = "SHABANG // DRAKE ft. TRAVIS SCOTT";
            midiSequence = new int[]{64, 64, 67, 69, 64, 64, 67, 62, 60, 60, 64, 67, 60, 60, 64, 59};
            durations = new int[]{300, 150, 300, 450, 300, 150, 300, 450, 300, 150, 300, 450, 300, 150, 300, 450};
        }

        isAutoplayRunning = true;
        autoplayThread = new Thread(() -> {
            try {
                for (int i = 0; i < midiSequence.length; i++) {
                    if (!isAutoplayRunning) break;

                    int targetMidiNote = midiSequence[i] + octaveShift;
                    int ms = durations[i];

                    int matchedKeyVisualId = -1;
                    for (int k = 0; k < 13; k++) {
                        if ((midiNoteOffsets[k] + octaveShift) == targetMidiNote) {
                            matchedKeyVisualId = k;
                            break;
                        }
                    }

                    if (matchedKeyVisualId != -1) isKeyActive[matchedKeyVisualId] = true;
                    midiChannel.noteOn(targetMidiNote, 105);
                    pianoPanel.repaint();

                    Thread.sleep(ms - 40);

                    if (matchedKeyVisualId != -1) isKeyActive[matchedKeyVisualId] = false;
                    midiChannel.noteOff(targetMidiNote);
                    pianoPanel.repaint();

                    Thread.sleep(40);
                }
            } catch (InterruptedException ignored) {}

            activeSongName = "NONE";
            isAutoplayRunning = false;
            pianoPanel.repaint();
        });
        autoplayThread.start();
    }

    private class PianoPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color bgDark = new Color(10, 14, 20);
            Color neonCyan = new Color(0, 229, 255);
            Color neonPink = new Color(255, 0, 128);
            Color darkGlass = new Color(22, 28, 38);
            Color textMuted = new Color(100, 130, 160);

            g2.setColor(bgDark);
            g2.fillRect(0, 0, getWidth(), getHeight());

            int topConsoleHeight = 85;
            int pianoHeight = getHeight() - topConsoleHeight - 20;
            int totalKeys = 13;
            int keyWidth = (getWidth() - 30) / totalKeys;
            int startX = 15;

            g2.setPaint(new GradientPaint(0, 0, new Color(15, 23, 36), 0, topConsoleHeight, new Color(8, 12, 18)));
            g2.fillRect(0, 0, getWidth(), topConsoleHeight);

            g2.setColor(neonCyan);
            g2.fillRect(0, topConsoleHeight - 2, getWidth(), 2);

            g2.setColor(neonCyan);
            g2.setFont(new Font("Monospaced", Font.BOLD, 15));
            g2.drawString("SYS_AUDIO // " + instrumentNames[currentProgramIndex], startX + 10, 25);

            g2.setFont(new Font("Monospaced", Font.PLAIN, 11));
            g2.setColor(textMuted);
            String octaveDisplay = (octaveShift == 0) ? "NORMAL" : (octaveShift > 0 ? "+" + (octaveShift/12) : "" + (octaveShift/12));
            g2.drawString("OCTAVE SHIFT: [" + octaveDisplay + "]  |  [←/→] MOVE  |  [↑/↓] INSTRUMENT", startX + 10, 45);
            g2.drawString("JUKEBOX DECK: [1] Song 1  [2] Song 2  [3] Song 3  [4] Für Elise  [5] Shabang  [0] KILL", startX + 10, 65);

            int sustainBoxX = getWidth() - 320;
            g2.setColor(darkGlass);
            g2.fillRect(sustainBoxX, 15, 290, 50);
            g2.setColor(isAutoplayRunning ? neonPink : new Color(40, 55, 75));
            g2.drawRect(sustainBoxX, 15, 290, 50);

            g2.setFont(new Font("Monospaced", Font.BOLD, 11));
            g2.setColor(isAutoplayRunning ? neonPink : textMuted);
            g2.drawString("AUTOPLAY CORE: " + (isAutoplayRunning ? "[ACTIVE]" : "[OFF]"), sustainBoxX + 15, 34);
            g2.setFont(new Font("Monospaced", Font.PLAIN, 10));
            g2.drawString("TRACK: " + activeSongName, sustainBoxX + 15, 50);

            for (int i = 0; i < totalKeys; i++) {
                int xCoord = startX + (i * keyWidth);
                boolean isVisualPressed = isKeyActive[i] || sustainedNotes[i];

                if (isVisualPressed) {
                    Color gradientBottom = isAutoplayRunning ? neonPink : new Color(0, 90, 255, 200);
                    g2.setPaint(new GradientPaint(xCoord, topConsoleHeight, new Color(0, 255, 230, 240),
                            xCoord, topConsoleHeight + pianoHeight, gradientBottom));
                    g2.fillRect(xCoord, topConsoleHeight, keyWidth, pianoHeight);

                    g2.setColor(Color.WHITE);
                    g2.fillRect(xCoord, topConsoleHeight + pianoHeight - 8, keyWidth, 8);
                    g2.setColor(isAutoplayRunning ? neonPink : neonCyan);
                    g2.setStroke(new BasicStroke(2.5f));
                    g2.drawRect(xCoord, topConsoleHeight, keyWidth, pianoHeight);
                } else {
                    g2.setColor(darkGlass);
                    g2.fillRect(xCoord, topConsoleHeight, keyWidth, pianoHeight);
                    g2.setColor(new Color(30, 42, 58));
                    g2.fillRect(xCoord, topConsoleHeight + pianoHeight - 8, keyWidth, 8);
                    g2.setColor(new Color(40, 54, 74));
                    g2.setStroke(new BasicStroke(1f));
                    g2.drawRect(xCoord, topConsoleHeight, keyWidth, pianoHeight);
                }

                g2.setColor(isVisualPressed ? Color.WHITE : neonCyan);
                g2.setFont(new Font("Monospaced", Font.BOLD, 14));

                int calculatedOctaveNumber = ((midiNoteOffsets[i] + octaveShift) / 12) - 1;
                g2.drawString(noteNames[i] + calculatedOctaveNumber, xCoord + (keyWidth / 2) - 14, topConsoleHeight + pianoHeight - 45);

                g2.setColor(isVisualPressed ? new Color(200, 240, 255) : textMuted);
                g2.setFont(new Font("Monospaced", Font.PLAIN, 10));

                String labelText = "[" + keyLabels[i] + "]";
                int stringWidth = g2.getFontMetrics().stringWidth(labelText);
                g2.drawString(labelText, xCoord + (keyWidth / 2) - (stringWidth / 2), topConsoleHeight + pianoHeight - 20);
            }
        }
    }
}