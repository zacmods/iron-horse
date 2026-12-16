package com.zacmods.ironhorse.train;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.world.phys.Vec3;

/**
 * The path a coupled cart's leader has travelled: its recent positions, oldest first. When the
 * leader backs up over its own path, the points it backs over are dropped, so the trail always
 * runs from where the leader is now back the way it came. A follower steers for the point a
 * fixed distance back along this trail, which keeps it on the leader's own track and makes it
 * impossible to slip past the leader, even on a bend where the straight line between the two
 * cuts across the curve.
 */
final class LeaderTrail {
	private static final double MIN_STEP = 0.05;
	private static final int MAX_POINTS = 96;

	final UUID leader;
	private final List<Vec3> points = new ArrayList<>();

	LeaderTrail(UUID leader) {
		this.leader = leader;
	}

	/**
	 * Adds the leader's current position, trimming anything it has backed over. When the leader
	 * has backed over the whole trail and is still pushing towards the follower, the trail is just
	 * the leader's position, so the follower is held straight in front of it. (Keeping a point
	 * the leader had already backed past would put that point on the wrong side of the leader,
	 * and steer the follower into it.)
	 */
	void record(Vec3 position, double keepLength, Vec3 follower) {
		// Backing up: the leader has moved back against the direction of the last step of the
		// trail, so the newest point is now ahead of it. (Comparing distances instead goes wrong
		// when the leader backs past a point in a single tick.)
		while (this.points.size() >= 2) {
			Vec3 newest = this.points.get(this.points.size() - 1);
			Vec3 before = this.points.get(this.points.size() - 2);
			if (newest.subtract(before).dot(position.subtract(newest)) < 0.0) {
				this.points.remove(this.points.size() - 1);
			} else {
				break;
			}
		}
		if (this.points.size() == 1 && position.distanceToSqr(follower) < this.points.get(0).distanceToSqr(follower)) {
			this.points.set(0, position);
			return;
		}
		if (this.points.isEmpty() || position.distanceToSqr(this.points.get(this.points.size() - 1)) >= MIN_STEP * MIN_STEP) {
			this.points.add(position);
		} else {
			this.points.set(this.points.size() - 1, position);
		}

		// Forget the far end once the trail is comfortably longer than we need.
		double length = 0;
		for (int i = this.points.size() - 1; i > 0; i--) {
			length += this.points.get(i).distanceTo(this.points.get(i - 1));
			if (length > keepLength) {
				this.points.subList(0, i - 1).clear();
				break;
			}
		}
		while (this.points.size() > MAX_POINTS) {
			this.points.remove(0);
		}
	}

	/**
	 * Direction the leader is travelling forward along its trail, measured over its last
	 * quarter block or so (a single tick's step is too short to be reliable at corners).
	 * Null if the trail is a single point.
	 */
	Vec3 headDirection() {
		Vec3 newest = this.points.get(this.points.size() - 1);
		for (int i = this.points.size() - 2; i >= 0; i--) {
			Vec3 d = newest.subtract(this.points.get(i));
			double len = Math.sqrt(d.x * d.x + d.z * d.z);
			if (len >= 0.25 || i == 0) {
				return len > 1.0E-4 ? new Vec3(d.x / len, 0.0, d.z / len) : null;
			}
		}
		return null;
	}

	/** Forward direction of the trail at the point the last {@link #pointBehind} call returned. */
	Vec3 targetDirection = Vec3.ZERO;

	/**
	 * The point {@code distance} back along the trail from the leader. If the trail is shorter
	 * than that (fresh coupling, or the leader backed up), it carries on to the follower's own
	 * position and, if need be, straight on past it. Also sets {@link #targetDirection}.
	 */
	Vec3 pointBehind(double distance, Vec3 follower) {
		double left = distance;
		Vec3 from = this.points.get(this.points.size() - 1);
		for (int i = this.points.size() - 2; i >= -1; i--) {
			Vec3 to = i >= 0 ? this.points.get(i) : follower;
			double step = from.distanceTo(to);
			if (step >= left && step > 1.0E-6) {
				this.targetDirection = from.subtract(to).scale(1.0 / step);
				return from.add(to.subtract(from).scale(left / step));
			}
			left -= step;
			if (i >= 0) {
				from = to;
			} else {
				// Past the follower: keep going in the same direction.
				Vec3 dir = step > 1.0E-6 ? to.subtract(from).scale(1.0 / step) : Vec3.ZERO;
				this.targetDirection = dir.scale(-1.0);
				return to.add(dir.scale(left));
			}
		}
		this.targetDirection = Vec3.ZERO;
		return follower;
	}
}
