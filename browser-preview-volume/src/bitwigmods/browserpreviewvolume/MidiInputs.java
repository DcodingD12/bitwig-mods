package bitwigmods.browserpreviewvolume;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Receiver;
import javax.sound.midi.Sequencer;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Synthesizer;
import javax.sound.midi.Transmitter;

/**
 * Listens to all MIDI inputs of the computer with Java's own MIDI support, next to Bitwig (macOS lets
 * several programs read the same input). Nothing is sent to any device. Plain Java, tested without Bitwig.
 *
 * Java on macOS keeps the device list it saw first: a device connected later only appears after a restart.
 */
public final class MidiInputs {
    /** One channel message; called on the system's MIDI thread. */
    public interface Listener {
        void message(String device, int status, int data1, int data2);
    }

    private final Listener listener;
    private final Map<String, MidiDevice> open = new HashMap<>();

    public MidiInputs(Listener listener) {
        this.listener = listener;
    }

    /**
     * Opens inputs that are new, closes ones that are gone, and returns the names of the open ones.
     * Problems with single devices are added to "problems".
     */
    public synchronized List<String> refresh(List<String> problems) {
        Map<String, MidiDevice.Info> present = new HashMap<>();
        for (MidiDevice.Info info : MidiSystem.getMidiDeviceInfo()) {
            try {
                MidiDevice device = MidiSystem.getMidiDevice(info);
                boolean input = device.getMaxTransmitters() != 0
                        && !(device instanceof Sequencer) && !(device instanceof Synthesizer);
                if (input) {
                    present.put(info.getDescription(), info); // for example "Arturia KeyStep 37"
                }
            } catch (Exception problem) {
                problems.add(info.getName() + ": " + problem);
            }
        }
        for (String name : new ArrayList<>(open.keySet())) {
            if (!present.containsKey(name)) {
                open.remove(name).close();
            }
        }
        present.forEach((name, info) -> {
            if (open.containsKey(name)) {
                return;
            }
            MidiDevice device = null;
            try {
                device = MidiSystem.getMidiDevice(info);
                device.open();
                Transmitter transmitter = device.getTransmitter();
                transmitter.setReceiver(receiver(name));
                open.put(name, device);
            } catch (Exception problem) {
                problems.add(name + ": " + problem);
                if (device != null) {
                    device.close();
                }
            }
        });
        List<String> names = new ArrayList<>(open.keySet());
        names.sort(null);
        return names;
    }

    private Receiver receiver(String name) {
        return new Receiver() {
            @Override
            public void send(MidiMessage message, long timeStamp) {
                if (message instanceof ShortMessage m) {
                    listener.message(name, m.getStatus(), m.getData1(), m.getData2());
                }
            }

            @Override
            public void close() {
            }
        };
    }
}
