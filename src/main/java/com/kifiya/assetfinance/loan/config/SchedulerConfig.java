package com.kifiya.assetfinance.loan.config;

import java.time.Duration;
import java.time.LocalTime;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.github.kagkarlsson.scheduler.task.schedule.Schedules;
import com.github.kagkarlsson.scheduler.task.schedule.Schedule;

/**
 * Configuration for the task scheduler
 */
@Configuration
public class SchedulerConfig {

	/**
	 * Daily schedule for tasks that run once a day
	 * 
	 * @return The daily schedule
	 */
	@Bean
	public Schedule dailySchedule() {
		// Run daily at 1:00 AM
		return Schedules.daily(LocalTime.of(1, 0));
	}

	/**
	 * Weekly schedule for tasks that run once a week
	 * 
	 * @return The weekly schedule
	 */
	@Bean
	public Schedule weeklySchedule() {
		// Run weekly on Monday at 2:00 AM
		return Schedules.cron("0 0 2 ? * MON");
	}

	/**
	 * Monthly schedule for tasks that run once a month
	 * 
	 * @return The monthly schedule
	 */
	@Bean
	public Schedule monthlySchedule() {
		// Run monthly on the 1st day at 3:00 AM
		return Schedules.cron("0 0 3 1 * ?");
	}

	/**
	 * Hourly schedule for tasks that run once an hour
	 * 
	 * @return The hourly schedule
	 */
	@Bean
	public Schedule hourlySchedule() {
		// Run every hour at the start of the hour
		return Schedules.fixedDelay(Duration.ofHours(1));
	}
}
