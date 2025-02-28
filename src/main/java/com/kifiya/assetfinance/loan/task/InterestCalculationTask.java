package com.kifiya.assetfinance.loan.task;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.github.kagkarlsson.scheduler.task.Task;
import com.github.kagkarlsson.scheduler.task.TaskInstance;
import com.github.kagkarlsson.scheduler.task.helper.RecurringTask;
import com.github.kagkarlsson.scheduler.task.helper.Tasks;
import com.github.kagkarlsson.scheduler.task.schedule.Schedule;
import com.kifiya.assetfinance.loan.service.InterestCalculationService;

import lombok.extern.slf4j.Slf4j;

/**
 * Task for calculating interest on loans
 */
@Slf4j
@Component
public class InterestCalculationTask {

	private static final String DAILY_TASK_NAME = "interest-calculation-daily-task";
	private static final String WEEKLY_TASK_NAME = "interest-calculation-weekly-task";
	private static final String MONTHLY_TASK_NAME = "interest-calculation-monthly-task";

	private final Task<Void> dailyTask;
	private final Task<Void> weeklyTask;
	private final Task<Void> monthlyTask;

	/**
	 * Constructor
	 * 
	 * @param interestCalculationService
	 *            The interest calculation service
	 * @param dailySchedule
	 *            The daily schedule
	 * @param weeklySchedule
	 *            The weekly schedule
	 * @param monthlySchedule
	 *            The monthly schedule
	 */
	public InterestCalculationTask(InterestCalculationService interestCalculationService, Schedule dailySchedule,
			Schedule weeklySchedule, Schedule monthlySchedule) {

		this.dailyTask = createTask(interestCalculationService, dailySchedule, DAILY_TASK_NAME, "DAILY");
		this.weeklyTask = createTask(interestCalculationService, weeklySchedule, WEEKLY_TASK_NAME, "WEEKLY");
		this.monthlyTask = createTask(interestCalculationService, monthlySchedule, MONTHLY_TASK_NAME, "MONTHLY");
	}

	/**
	 * Create a task
	 * 
	 * @param interestCalculationService
	 *            The interest calculation service
	 * @param schedule
	 *            The schedule
	 * @param taskName
	 *            The task name
	 * @param frequency
	 *            The frequency
	 * @return The task
	 */
	private Task<Void> createTask(InterestCalculationService interestCalculationService, Schedule schedule,
			String taskName, String frequency) {

		String taskInstanceId = UUID.randomUUID().toString();

		RecurringTask<Void> task = Tasks.recurring(taskName, schedule).execute((taskInstance, executionContext) -> {
			try {
				LocalDate calculationDate = LocalDate.now();
				log.info("Running interest calculation task for frequency {} on date {}", frequency, calculationDate);
				int processed = interestCalculationService.processInterestCalculations(frequency, calculationDate);
				log.info("Processed interest calculations for {} loans", processed);
			} catch (Exception e) {
				log.error("Error processing interest calculations: {}", e.getMessage(), e);
				throw e;
			}
		});

		return task;
	}

	/**
	 * Get the daily task instance
	 * 
	 * @return The task instance
	 */
	public TaskInstance<Void> getDailyTaskInstance() {
		return dailyTask.instance("interest-calculation-daily");
	}

	/**
	 * Get the weekly task instance
	 * 
	 * @return The task instance
	 */
	public TaskInstance<Void> getWeeklyTaskInstance() {
		return weeklyTask.instance("interest-calculation-weekly");
	}

	/**
	 * Get the monthly task instance
	 * 
	 * @return The task instance
	 */
	public TaskInstance<Void> getMonthlyTaskInstance() {
		return monthlyTask.instance("interest-calculation-monthly");
	}
}
