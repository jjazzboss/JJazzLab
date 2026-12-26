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
package org.jjazz.rhythmmusicgeneration.api;

import java.text.ParseException;
import java.util.List;
import org.jjazz.chordleadsheet.api.item.ExtChordSymbol;
import org.jjazz.phrase.api.NoteEvent;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

public class PhraseUtilitiesTest
{

    /**
     * Several voicings of the destination chord can be equally close to the source chord. The one that is kept must not depend on
     * the iteration order of a HashMap whose keys are an enum: that order follows identity hash codes, which can differ from one
     * run of the program to the next, and the same song was then arranged in two ways.
     */
    @Test
    public void equallyGoodVoicingsAreSettledTheSameWayOnEveryRun() throws ParseException
    {
        // E G C E over CM7, played on D: D F# A D and F# A D F# are equally close
        assertEquals(List.of(50, 54, 57, 74), fitChord("CM7", "D", 52, 55, 60, 76));
    }

    @Test
    public void theLowestOfEquallyGoodVoicingsIsKept() throws ParseException
    {
        // B E G C over CM7, played on F#m: A C# F# A and A F# A C# are equally close
        assertEquals(List.of(57, 61, 66, 69), fitChord("CM7", "F#m", 59, 64, 67, 72));
    }

    @Test
    public void aVoicingWithoutAnEqualIsFittedAsBefore() throws ParseException
    {
        assertEquals(List.of(57, 62, 64, 69), fitChord("CM7", "D2", 60, 64, 67, 71));
        assertEquals(List.of(57, 62, 67, 69), fitChord("CM7", "Dsus", 60, 64, 67, 71));
    }

    /**
     * @return The pitches of the source notes, played together, when fitted to another chord
     */
    private static List<Integer> fitChord(String sourceChord, String destChord, int... sourcePitches) throws ParseException
    {
        var src = new SourcePhrase(0, ExtChordSymbol.get(sourceChord));
        for (int pitch : sourcePitches)
        {
            src.add(new NoteEvent(pitch, 1, 80, 0));
        }
        var fitted = PhraseUtilities.fitChordPhrase2ChordSymbol(src, ExtChordSymbol.get(destChord));
        return fitted.stream().map(NoteEvent::getPitch).sorted().toList();
    }
}
