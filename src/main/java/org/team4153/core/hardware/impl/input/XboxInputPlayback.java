package org.team4153.core.hardware.impl.input;

import java.util.function.Supplier;

import org.team4153.core.auto.recording.XBoxRecordingElement;

/** Reads from a supplier of {@link org.team4153.core.auto.recording.XBoxRecordingElement}s
 * and outputs the state of the active one.
 */
public class XboxInputPlayback extends XboxInputSource {
  protected volatile XBoxRecordingElement elem;
  protected final Supplier<XBoxRecordingElement> supplier;

  /** Constructs an XboxInputPlayback with the given supplier. This supplier is
   * used to provide the playback with the active record.
   */
  public XboxInputPlayback(String name, Supplier<XBoxRecordingElement> supplier) {
    super(name);

    this.supplier = supplier;
    this.elem = supplier.get();
  }

  /// fetches the next element from the supplier
  public void next() {
    elem = supplier.get();
  }


  @Override
  public boolean a() {
    return elem.a();
  }

  @Override
  public boolean south() {
    return elem.south();
  }

  @Override
  public boolean b() {
    return elem.b();
  }

  @Override
  public boolean east() {
    return elem.east();
  }

  @Override
  public boolean x() {
    return elem.x();
  }

  @Override
  public boolean west() {
    return elem.west();
  }

  @Override
  public boolean y() {
    return elem.y();
  }

  @Override
  public boolean north() {
    return elem.north();
  }


  @Override
  public boolean dPadDown() {
    return elem.dPadDown();
  }

  @Override
  public boolean dPadLeft() {
    return elem.dPadLeft();
  }

  @Override
  public boolean dPadRight() {
    return elem.dPadRight();
  }

  @Override
  public boolean dPadUp() {
    return elem.dPadUp();
  }


  @Override
  public boolean leftBumper() {
    return elem.leftBumper();
  }

  @Override
  public boolean rightBumper() {
    return elem.rightBumper();
  }


  @Override
  public boolean leftStick() {
    return elem.leftStick();
  }

  @Override
  public boolean rightStick() {
    return elem.rightStick();
  }


  @Override
  public boolean menu() {
    return elem.menu();
  }

  @Override
  public boolean start() {
    return elem.start();
  }

  @Override
  public boolean view() {
    return elem.view();
  }

  @Override
  public boolean back() {
    return elem.back();
  }

  @Override
  public boolean xbox() {
    return elem.xbox();
  }

  @Override
  public boolean guide() {
    return elem.guide();
  }


  @Override
  public float leftX() {
    return elem.leftX();
  }

  @Override
  public float leftY() {
    return elem.leftY();
  }

  @Override
  public float rightX() {
    return elem.rightX();
  }

  @Override
  public float rightY() {
    return elem.rightY();
  }


  @Override
  public float leftTrigger() {
    return elem.leftTrigger();
  }

  @Override
  public float rightTrigger() {
    return elem.rightTrigger();
  }
}
