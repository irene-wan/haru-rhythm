package com.harurhythm.app;
import org.junit.Test;
import static org.junit.Assert.*;
public final class GazePacingTest {
 @Test public void activeDivisorIsDisplayAlignedAndIdleIsNear30Hz(){
  assertEquals(1,VillageSceneView.frameDivisor(60,true));
  assertEquals(1,VillageSceneView.frameDivisor(90,true));
  assertEquals(2,VillageSceneView.frameDivisor(120,true));
  assertEquals(2,VillageSceneView.frameDivisor(60,false));
  assertEquals(3,VillageSceneView.frameDivisor(90,false));
  assertEquals(4,VillageSceneView.frameDivisor(120,false));
 }
}
