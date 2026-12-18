# ArixoCut editor test build

This isolated patch changes the Android checkout, not the live Google AI Studio project.

## Included
- The two trim handles move their own edge. Sub-40 ms motion is no longer discarded. A drag is a single undo/save action; a cancelled drag restores the starting timeline. The right handle does not extend beyond the source boundary known at drag start.
- Scrubbing no longer competes with auto-follow during scrolling. Paused previews seek to small changes. Clips use half-open timeline boundaries and a changed source opens at its trimmed timestamp. The playback tick uses elapsed time and the idle preview no longer runs its own continuous effects animation.
- Basic MP4 export uses a Media3 composition with ordered, trimmed video clips, plain timed captions and one looping music track. FPS is a ceiling, not frame interpolation; the completion panel reports measured average FPS. GIF/Lossless are not advertised in the export sheet, and a failed Gallery save cannot report success.
- Advanced timeline effects remain incomplete: cuts are hard, captions use a basic renderer, and overlays/stickers/keyframed edits are rejected rather than silently dropped. Preloading, virtualized filmstrips, complete preview/export parity and hardware profiling are follow-up work.

## Android smoke test
1. Open with Android Studio using the original AI Studio Firebase/signing setup. Install a debug build on the Motorola using **Run**.
2. Import two visibly different local clips. Slowly drag each edge; verify that the picture moves, the opposite edge stays fixed, and one Undo restores the original.
3. Scrub back and forth near the cut; watch that the right clip and its trimmed frame appear. Pause and move by less than 250 ms.
4. Add a caption across the cut and one music track, select 1080p MP4 (H.264), and export. Check duration, both clips, Hindi text and music in the Gallery. Recheck on 4K footage and report encoder or memory errors separately.
5. Only after the smoke test passes, compare 15 seconds of scrubbing and ten cut transitions on the phone with the unchanged build. No FPS or CapCut-equivalence claim should be made before measuring.
