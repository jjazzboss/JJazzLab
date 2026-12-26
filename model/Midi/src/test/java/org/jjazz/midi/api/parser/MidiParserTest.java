/*
 *  DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS HEADER.
 *
 *  Copyright @2019 Jerome Lelasseux. All rights reserved.
 *
 *  This file is part of the JJazzLab software.
 *
 *  JJazzLab is free software: you can redistribute it and/or modify
 *  it under the terms of the Lesser GNU General Public License (LGPLv3)
 *  as published by the Free Software Foundation, either version 3 of the License,
 *  or (at your option) any later version.
 *
 *  JJazzLab is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU Lesser General Public License for more details.
 *
 *  You should have received a copy of the GNU Lesser General Public License
 *  along with JJazzLab.  If not, see <https://www.gnu.org/licenses/>
 *
 *  Contributor(s):
 */
package org.jjazz.midi.api.parser;

import java.util.ArrayList;
import java.util.List;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.Sequence;
import javax.sound.midi.ShortMessage;
import org.jjazz.harmony.api.Note;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/**
 * The notes MidiParser makes from Note On and Note Off events.
 */
final class MidiParserTest
{

    private static final int TICKS_PER_BEAT = 480;
    private static final int CHANNEL = 3;
    private static final int OTHER_CHANNEL = 5;
    private static final int KEY = 55;

    /**
     * A parsed note, with position and duration in ticks, on the channel the listener was last told.
     */
    private record ParsedNote(int channel, int pitch, long position, long duration, int velocity)
    {

    }

    @Test
    void separateNotesOfOneKeyAreKept() throws InvalidMidiDataException
    {
        var notes = parse(noteOn(0, 70), noteOff(470), noteOn(480, 80), noteOff(950));
        assertEquals(List.of(new ParsedNote(CHANNEL, KEY, 0, 470, 70), new ParsedNote(CHANNEL, KEY, 480, 470, 80)), notes);
    }

    @Test
    void keyPlayedAgainBeforeItsNoteOffKeepsBothNotes() throws InvalidMidiDataException
    {
        // The first note ends 2 ticks after the second one has started
        var notes = parse(noteOn(5, 70), noteOn(960, 80), noteOff(962), noteOff(1917));
        assertEquals(List.of(new ParsedNote(CHANNEL, KEY, 5, 955, 70), new ParsedNote(CHANNEL, KEY, 960, 957, 80)), notes);
    }

    @Test
    void keyPlayedAgainBeforeItsNoteOffWithVelocityZero() throws InvalidMidiDataException
    {
        // Same as above, when the file writes its Note Offs as Note Ons with velocity 0
        var notes = parse(noteOn(5, 70), noteOn(960, 80), noteOn(962, 0), noteOn(1917, 0));
        assertEquals(List.of(new ParsedNote(CHANNEL, KEY, 5, 955, 70), new ParsedNote(CHANNEL, KEY, 960, 957, 80)), notes);
    }

    @Test
    void keyPlayedThreeTimesWhileItSounds() throws InvalidMidiDataException
    {
        var notes = parse(noteOn(0, 70), noteOn(480, 80), noteOn(960, 90), noteOff(970), noteOff(980), noteOff(1440));
        assertEquals(List.of(new ParsedNote(CHANNEL, KEY, 0, 480, 70), new ParsedNote(CHANNEL, KEY, 480, 480, 80),
                new ParsedNote(CHANNEL, KEY, 960, 480, 90)), notes);
    }

    @Test
    void keyPlayedAgainAfterAnotherChannelKeepsItsChannel() throws InvalidMidiDataException
    {
        // The last event before the key is played again belongs to another channel
        var notes = parse(noteOn(5, 70), noteOn(OTHER_CHANNEL, 100, 60), noteOff(OTHER_CHANNEL, 200), noteOn(960, 80), noteOff(962), noteOff(1917));
        assertEquals(List.of(new ParsedNote(CHANNEL, KEY, 5, 955, 70), new ParsedNote(OTHER_CHANNEL, KEY, 100, 100, 60),
                new ParsedNote(CHANNEL, KEY, 960, 957, 80)), notes);
    }

    // =================================================================================================
    // Private methods
    // =================================================================================================
    private static MidiEvent noteOn(long tick, int velocity) throws InvalidMidiDataException
    {
        return noteOn(CHANNEL, tick, velocity);
    }

    private static MidiEvent noteOn(int channel, long tick, int velocity) throws InvalidMidiDataException
    {
        return new MidiEvent(new ShortMessage(ShortMessage.NOTE_ON, channel, KEY, velocity), tick);
    }

    private static MidiEvent noteOff(long tick) throws InvalidMidiDataException
    {
        return noteOff(CHANNEL, tick);
    }

    private static MidiEvent noteOff(int channel, long tick) throws InvalidMidiDataException
    {
        return new MidiEvent(new ShortMessage(ShortMessage.NOTE_OFF, channel, KEY, 0), tick);
    }

    /**
     * Parse a one-track sequence made of the specified events.
     *
     * @param events
     * @return The parsed notes ordered by position
     */
    private static List<ParsedNote> parse(MidiEvent... events) throws InvalidMidiDataException
    {
        var sequence = new Sequence(Sequence.PPQ, TICKS_PER_BEAT);
        var track = sequence.createTrack();
        for (var event : events)
        {
            track.add(event);
        }

        List<ParsedNote> res = new ArrayList<>();
        var parser = new MidiParser();
        parser.addParserListener(new MidiParserListenerAdapter()
        {
            private int channel = -1;

            @Override
            public void onChannelChanged(byte channel)
            {
                this.channel = channel;
            }

            @Override
            public void onNoteParsed(Note note, float positionInBeats)
            {
                res.add(new ParsedNote(channel, note.getPitch(), Math.round(positionInBeats * TICKS_PER_BEAT),
                        Math.round(note.getDurationInBeats() * TICKS_PER_BEAT), note.getVelocity()));
            }
        });
        parser.parse(sequence, "test");

        res.sort((n1, n2) -> Long.compare(n1.position(), n2.position()));
        return res;
    }
}
