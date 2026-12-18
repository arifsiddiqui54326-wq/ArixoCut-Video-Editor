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

## Playback queue and filmstrip smoke test

1. Open a project with three local videos with visibly different scenes and audio. Include two occurrences of the same source with different trim ranges.
2. Play across both cuts. Check for a stale/black frame, wrong starting frame, audio continuing beyond a trim, or audio from another clip. Compare to the prior branch build at the same output resolution.
3. Pause, scrub backward across a cut, reorder clips, trim both sides of a clip, and undo. Check that the active preview and thumbnails follow the changed source ranges. Run a clip/photo/clip project as well. Cuts that cross photos/chroma-key rendering still recreate the video preview.
4. Scroll a many-clip timeline and zoom. Offscreen filmstrips should not decode video frames; shots with long GOPs may still share a sync frame.
5. Add captions and one music track, then export 1080p MP4. Compare clip order, trim points, caption timing, and music with the preview. Check Gallery and re-open the exported file.

The same ExoPlayer playlist is retained during direct video-to-video cuts. It requests a 1.5-second next-item preload and pauses at each trimmed end until the timeline changes clips. This is not a claim of measured smoothness or a full player-clock migration. Android device and MP4 smoke tests are required before release.

## Arixo Signature transitions

- In Transitions → Arixo Signature, select Focus Iris, Amber Flare, or Cinema Shutter. Tiles animate on the same drawing code as preview and export.
- Use 2–3 contiguous trimmed main-track videos. Set a duration, scrub across each cut in both directions, then play normally. Changing duration should take one Undo. Reopen the saved project to verify duration persistence. The chosen transition applies to each cut, not per-cut independently.
- Export a 1080p MP4 with a caption across a cut. Verify the same transition shape and timing and that captions stay legible. Test the six-second C → A → B project from the test kit.
- On one clip there is no cut. On two or more clips, legacy transitions are preview-only and report a clear error instead of disappearing from export. Select None or an Arixo Signature transition. These are masked cuts, not overlapping two-source dissolves.
- Timing unit tests and Android API compilation do not verify device codecs or end-to-end MP4 parity. Do not merge into the release branch until the Android smoke test passes.
