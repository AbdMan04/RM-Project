package com.rms.dao;

import com.rms.model.ResourceStatus;

import java.time.LocalTime;

/** The columns read while holding the resource row lock (SELECT ... FOR UPDATE). */
public record LockedResource(int id, String name, ResourceStatus status,
                             LocalTime openTime, LocalTime closeTime, int departmentId) {
}
