# Soft cat voice, 3.2.7

The previous pitched-up meow was reported too harsh. The greeting is now an actual soft closed-mouth trill, [Cat trill 6](https://freesound.org/people/MBPL/sounds/668823/) by MBPL (CC0 1.0), using a 0.65 s trimmed mono recording, no pitch elevation, gentle filtering (85 Hz high-pass, 3.8 kHz low-pass), compression, 35/80 ms fades, and reduced gain. The app uses a fixed natural rate and per-stream gain 0.25, purr 0.18, allowing the user's media/quiet-mode settings to remain authoritative. No notification sounds or health logic changed.

Decoded file peak is -12.9 dBFS vs the earlier -4.7 dBFS, and intended playback peak is approximately -24.9 dBFS vs -12.9 dBFS (12 dB lower, approximately one-quarter amplitude). This is file analysis, not a calibrated phone-speaker or human perceptual test. A SoundPool shadow test locks the quiet gain, natural rate, no looping, and mute behavior.
