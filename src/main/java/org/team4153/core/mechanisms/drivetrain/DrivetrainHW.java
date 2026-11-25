package org.team4153.core.mechanisms.drivetrain;

import org.wpilib.command3.Mechanism;
import org.wpilib.math.kinematics.*;
import org.wpilib.networktables.NetworkTableInstance;
import org.wpilib.networktables.StructArrayPublisher;
import org.wpilib.networktables.StructArrayTopic;
import org.wpilib.networktables.StructPublisher;
import org.wpilib.networktables.StructTopic;

import org.team4153.core.mechanisms.MechanismLowLevel;

/** Drivetrain hardware api.
 *
 * @param <D>		a module of the drivetrain, such as a swerve
 * @param <A>		data that determines the acceleration of a module
 * @param <V>   data that determines the velocity of a module
 * @param <P>		data that determines the position of a module
 * @param <K>		the kinematics class
 * @param <O>		the odometry class
 * @param <O3>	the odometry 3d class
 */
public abstract class DrivetrainHW<
	D,
	A,
	V,
	P,
	K  extends Kinematics<?, ?, ?>,
	O  extends Odometry<?>,
	O3 extends Odometry3d<?>
> implements Mechanism, MechanismLowLevel {

	/** Maximum speed */
	public final double maxSpeed, maxAngularSpeed;

	//protected final StructTopic<ChassisAccelerations> chassisAccelerationsTopic =
	//	NetworkTableInstance
	//	.getDefault()
	//	.getStructTopic(
	//		"/SmartDashboard/ChassisAccelerationActual",
	//		ChassisAccelerations.struct
	//	);

	protected final StructTopic<ChassisVelocities> chassisVelocitiesTopic =
		NetworkTableInstance
		.getDefault()
		.getStructTopic(
			"/SmartDashboard/ChassisVelocityActual",
			ChassisVelocities.struct
		);

	//protected final StructPublisher<ChassisAccelerations> chassisAccelerationsPublisher =
	//	chassisAccelerationsTopic.publish();

	protected final StructPublisher<ChassisVelocities>	chassisVelocitiesPublisher =
		chassisVelocitiesTopic.publish();


	protected final StructArrayTopic<V>			velocityTopic;
	protected final StructArrayPublisher<V>	velocityPublisher;
	//protected final StructArrayTopic<A>			accelerationTopic;
	//protected final StructArrayPublisher<A>	accelerationPublisher;


	public DrivetrainHW(
		StructArrayTopic<V> velocityTopic,
		//StructArrayTopic<A> accelerationTopic,
		double maxSpeed,
		double maxAngularSpeed
	) {
		this.maxSpeed = maxSpeed;
		this.maxAngularSpeed = maxAngularSpeed;
		this.velocityTopic = velocityTopic;
		this.velocityPublisher = velocityTopic.publish();
		//this.accelerationTopic = accelerationTopic;
		//this.accelerationPublisher = accelerationTopic.publish();
	}


	/** Set the desired velocities of all drive modules */
	public abstract void setDesiredVelocities(V[] velocities);
	
	/** Return the current positions of all drive modules */
	public abstract P[] positions();

	/** Return the current velocities of all drive modules */
	public abstract V[] velocities();

	/* Return the current accelerations of all drive modules *
	public abstract A[] accelerations();*/
}
