# PIXY DUAL CLASH 2 (client-only, Fabric 1.21.11)

**Status: syntax-checked; timeline and choreography simulated. Not compiled against Minecraft, not run, not tested with Flashback.**

Only your client installs it (with Fabric API). Build with JDK 25 (the GitHub workflow must say java-version '25').

## Use
    /dualclash attacker Name
    /dualclash defender Name
    /dualclash distance 60        (or 20)
    /dualclash center             (optional: your position; `center clear` to undo)
    /dualclash start | pause | resume | restart | stop | status | reload
    /dualclash camera cinematic | free | reset

Both fighters only need to be loaded nearby; their direction from each other sets the fight axis, and the
staging distance is drawn visually. The 60-block preset needs a flat clear lane 61 blocks long, 4 wide, 5 high.

## Scenes (about 60 s)
1. Walk, sprint, jump, fist collision, recoil. 2. Underground ambush, turn and block.
3. Low kick against flying kick, darkness and fog. 4. Leg catch, swing, throw, chase, chin punch.

## Flashback
1. Start Flashback recording BEFORE `/dualclash start`.
2. Open the replay with the mod still installed. The fight rebuilds itself from the saved take
   (config/pixydualclash-takes.json) at the same world time, in free camera mode.
3. Use Flashback's camera, pause and seek. Do not delete the takes file, and record on the same computer.

This does not use a Flashback API. It relies on the replay reproducing world game time and player names,
and on detecting the replay by class name. All three need testing. Particles restart from the point you seek to.
The darkening is a screen overlay and may not appear in exported video.

## Limits
- Other players see nothing and are not frozen or protected.
- Targets must be player-type entities (players, fake players, mannequins), not mobs.
- No elbows/knees, no real volumetric fog or air distortion, no custom lighting.
- Slow motion slows the fight's own timeline, not the world.
- Cracks are visual only.

## Config: config/pixydualclash.json
animationSpeed, sceneSeconds (4), slowMotionFactor, slowMotionTicks, stagingDistance, cameraMode, darkness,
fogIntensity, cameraDistance, cameraShake, shockwaveRadius, particleIntensity, finalKickStrength, sounds,
groundCracks. Delete an old config file so the new scene lengths apply.
