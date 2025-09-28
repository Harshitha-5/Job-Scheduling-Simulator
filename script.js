// Job Scheduling Simulator - Frontend JavaScript

class JobSchedulerUI {
    constructor() {
        this.jobCounter = 1;
        this.maxJobs = 10;
        this.init();
    }

    init() {
        // Initialize event listeners when DOM is loaded
        if (document.readyState === 'loading') {
            document.addEventListener('DOMContentLoaded', () => this.setupEventListeners());
        } else {
            this.setupEventListeners();
        }
    }

    setupEventListeners() {
        // Input page functionality
        const addJobBtn = document.getElementById('addJobBtn');
        const resetBtn = document.getElementById('resetBtn');
        const jobForm = document.getElementById('jobForm');

        if (addJobBtn) {
            addJobBtn.addEventListener('click', () => this.addJobRow());
        }

        if (resetBtn) {
            resetBtn.addEventListener('click', () => this.resetForm());
        }

        if (jobForm) {
            jobForm.addEventListener('submit', (e) => this.handleFormSubmit(e));
        }

        // Result page functionality
        if (window.location.pathname.includes('result.html')) {
            this.loadResults();
        }

        // Update remove button states
        this.updateRemoveButtons();
    }

    addJobRow() {
        const jobRows = document.getElementById('jobRows');
        const currentRows = jobRows.children.length;

        if (currentRows >= this.maxJobs) {
            this.showError(`Maximum of ${this.maxJobs} jobs allowed`);
            return;
        }

        this.jobCounter++;
        const newRow = document.createElement('div');
        newRow.className = 'job-row';
        
        newRow.innerHTML = `
            <div class="input-group">
                <label for="jobName${this.jobCounter}">Job Name:</label>
                <input type="text" id="jobName${this.jobCounter}" name="jobName" required placeholder="e.g., Task ${String.fromCharCode(64 + this.jobCounter)}">
            </div>
            <div class="input-group">
                <label for="deadline${this.jobCounter}">Deadline:</label>
                <input type="number" id="deadline${this.jobCounter}" name="deadline" required min="1" placeholder="e.g., ${this.jobCounter + 1}">
            </div>
            <div class="input-group">
                <label for="profit${this.jobCounter}">Profit:</label>
                <input type="number" id="profit${this.jobCounter}" name="profit" required min="0" step="0.01" placeholder="e.g., ${(this.jobCounter * 25).toFixed(2)}">
            </div>
            <button type="button" class="remove-row" onclick="jobScheduler.removeJobRow(this)">Remove</button>
        `;

        jobRows.appendChild(newRow);
        this.updateRemoveButtons();
        this.hideError();

        // Focus on the new job name input
        document.getElementById(`jobName${this.jobCounter}`).focus();
    }

    removeJobRow(button) {
        const jobRow = button.parentElement;
        const jobRows = document.getElementById('jobRows');
        
        if (jobRows.children.length > 1) {
            jobRow.remove();
            this.updateRemoveButtons();
            this.hideError();
        }
    }

    updateRemoveButtons() {
        const jobRows = document.getElementById('jobRows');
        if (!jobRows) return;

        const removeButtons = jobRows.querySelectorAll('.remove-row');
        const shouldDisable = jobRows.children.length <= 1;

        removeButtons.forEach(button => {
            button.disabled = shouldDisable;
        });
    }

    resetForm() {
        if (confirm('Are you sure you want to reset all job entries?')) {
            const jobRows = document.getElementById('jobRows');
            
            // Remove all rows except the first one
            while (jobRows.children.length > 1) {
                jobRows.removeChild(jobRows.lastChild);
            }

            // Clear the first row
            const firstRow = jobRows.children[0];
            const inputs = firstRow.querySelectorAll('input');
            inputs.forEach(input => {
                input.value = '';
            });

            this.jobCounter = 1;
            this.updateRemoveButtons();
            this.hideError();

            // Focus on first input
            const firstInput = firstRow.querySelector('input[name="jobName"]');
            if (firstInput) firstInput.focus();
        }
    }

    async handleFormSubmit(e) {
        e.preventDefault();
        
        try {
            const jobs = this.collectJobData();
            
            if (jobs.length === 0) {
                this.showError('Please enter at least one job');
                return;
            }

            // Validate job data
            const validationError = this.validateJobs(jobs);
            if (validationError) {
                this.showError(validationError);
                return;
            }

            this.hideError();
            this.showLoadingState(true);

            // Send data to backend
            const response = await this.submitJobs(jobs);
            
            if (response.success) {
                // Store results in sessionStorage and redirect
                sessionStorage.setItem('schedulingResults', JSON.stringify(response.data));
                window.location.href = 'result.html';
            } else {
                this.showError(response.message || 'An error occurred while processing jobs');
            }

        } catch (error) {
            console.error('Form submission error:', error);
            this.showError('Connection error. Please check if the server is running.');
        } finally {
            this.showLoadingState(false);
        }
    }

    collectJobData() {
        const jobRows = document.querySelectorAll('.job-row');
        const jobs = [];

        jobRows.forEach((row, index) => {
            const nameInput = row.querySelector('input[name="jobName"]');
            const deadlineInput = row.querySelector('input[name="deadline"]');
            const profitInput = row.querySelector('input[name="profit"]');

            if (nameInput && deadlineInput && profitInput) {
                const name = nameInput.value.trim();
                const deadline = parseInt(deadlineInput.value);
                const profit = parseFloat(profitInput.value);

                if (name && !isNaN(deadline) && !isNaN(profit)) {
                    jobs.push({
                        name: name,
                        deadline: deadline,
                        profit: profit
                    });
                }
            }
        });

        return jobs;
    }

    validateJobs(jobs) {
        for (let i = 0; i < jobs.length; i++) {
            const job = jobs[i];
            
            if (!job.name || job.name.length === 0) {
                return `Job ${i + 1}: Job name is required`;
            }
            
            if (job.deadline < 1) {
                return `Job ${i + 1}: Deadline must be at least 1`;
            }
            
            if (job.profit < 0) {
                return `Job ${i + 1}: Profit cannot be negative`;
            }
        }

        // Check for duplicate job names
        const names = jobs.map(job => job.name.toLowerCase());
        const duplicates = names.filter((name, index) => names.indexOf(name) !== index);
        if (duplicates.length > 0) {
            return `Duplicate job names found: ${[...new Set(duplicates)].join(', ')}`;
        }

        return null;
    }

    async submitJobs(jobs) {
        const response = await fetch('http://localhost:5000/api/schedule', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({ jobs: jobs })
        });

        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }

        return await response.json();
    }

    loadResults() {
        const resultsData = sessionStorage.getItem('schedulingResults');
        const loadingMessage = document.getElementById('loadingMessage');
        const noResultsMessage = document.getElementById('noResultsMessage');
        const resultsContent = document.getElementById('resultsContent');

        if (loadingMessage) loadingMessage.style.display = 'none';

        if (!resultsData) {
            if (noResultsMessage) noResultsMessage.style.display = 'block';
            return;
        }

        try {
            const data = JSON.parse(resultsData);
            this.displayResults(data);
            if (resultsContent) resultsContent.style.display = 'block';
        } catch (error) {
            console.error('Error parsing results:', error);
            if (noResultsMessage) noResultsMessage.style.display = 'block';
        }
    }

    displayResults(data) {
        // Update summary statistics
        const scheduledCountEl = document.getElementById('scheduledCount');
        const totalProfitEl = document.getElementById('totalProfit');

        if (scheduledCountEl) {
            scheduledCountEl.textContent = data.scheduledJobs.length;
        }

        if (totalProfitEl) {
            totalProfitEl.textContent = `₹${data.totalProfit.toFixed(2)}`;
        }

        // Display time slots visualization
        this.displayTimeSlots(data);

        // Display scheduled jobs table
        this.displayScheduledJobs(data.scheduledJobs);

        // Display unscheduled jobs if any
        if (data.unscheduledJobs && data.unscheduledJobs.length > 0) {
            this.displayUnscheduledJobs(data.unscheduledJobs);
        }
    }

    displayTimeSlots(data) {
        const timeSlotsContainer = document.getElementById('timeSlots');
        if (!timeSlotsContainer) return;

        const maxSlot = Math.max(
            ...data.scheduledJobs.map(job => job.timeSlot),
            ...data.unscheduledJobs.map(job => job.deadline)
        );

        timeSlotsContainer.innerHTML = '';

        for (let slot = 1; slot <= maxSlot; slot++) {
            const slotDiv = document.createElement('div');
            slotDiv.className = 'time-slot';
            
            const scheduledJob = data.scheduledJobs.find(job => job.timeSlot === slot);
            
            if (scheduledJob) {
                slotDiv.classList.add('occupied');
                slotDiv.innerHTML = `
                    <div>Slot ${slot}</div>
                    <div style="font-size: 0.9em; margin-top: 0.5rem;">${scheduledJob.name}</div>
                `;
            } else {
                slotDiv.classList.add('empty');
                slotDiv.innerHTML = `<div>Slot ${slot}</div><div style="font-size: 0.8em; opacity: 0.7;">Available</div>`;
            }

            timeSlotsContainer.appendChild(slotDiv);
        }
    }

    displayScheduledJobs(scheduledJobs) {
        const tableBody = document.getElementById('jobsTableBody');
        if (!tableBody) return;

        tableBody.innerHTML = '';

        // Sort by time slot
        const sortedJobs = [...scheduledJobs].sort((a, b) => a.timeSlot - b.timeSlot);

        sortedJobs.forEach(job => {
            const row = document.createElement('tr');
            row.innerHTML = `
                <td>${job.timeSlot}</td>
                <td>${job.name}</td>
                <td>${job.deadline}</td>
                <td>$${job.profit.toFixed(2)}</td>
            `;
            tableBody.appendChild(row);
        });
    }

    displayUnscheduledJobs(unscheduledJobs) {
        const unscheduledSection = document.getElementById('unscheduledSection');
        const tableBody = document.getElementById('unscheduledTableBody');
        
        if (!unscheduledSection || !tableBody) return;

        unscheduledSection.style.display = 'block';
        tableBody.innerHTML = '';

        unscheduledJobs.forEach(job => {
            const row = document.createElement('tr');
            row.innerHTML = `
                <td>${job.name}</td>
                <td>${job.deadline}</td>
                <td>$${job.profit.toFixed(2)}</td>
                <td>No available slot within deadline</td>
            `;
            tableBody.appendChild(row);
        });
    }

    showError(message) {
        const errorElement = document.getElementById('errorMessage');
        if (errorElement) {
            errorElement.textContent = message;
            errorElement.style.display = 'block';
        }
    }

    hideError() {
        const errorElement = document.getElementById('errorMessage');
        if (errorElement) {
            errorElement.style.display = 'none';
        }
    }

    showLoadingState(loading) {
        const submitButton = document.querySelector('button[type="submit"]');
        if (submitButton) {
            if (loading) {
                submitButton.disabled = true;
                submitButton.textContent = 'Processing...';
            } else {
                submitButton.disabled = false;
                submitButton.textContent = 'Schedule Jobs';
            }
        }
    }
}

// Global instance
const jobScheduler = new JobSchedulerUI();

// Expose removeJobRow function globally for onclick handlers
window.removeJobRow = (button) => jobScheduler.removeJobRow(button);