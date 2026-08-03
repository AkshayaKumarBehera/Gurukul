-- Seed the job-title taxonomy from the PRD (Prompt 1) — there's no
-- create-job-title endpoint in this pass since the set is fixed reference
-- data, the same judgment call as Prompt 3's lookup tables.

INSERT INTO hiring.job_titles (id, code, name, role_category, default_eligibility_body) VALUES
    ('a0000000-0000-0000-0000-000000000001', 'professor', 'Professor', 'TEACHING', 'UGC'),
    ('a0000000-0000-0000-0000-000000000002', 'associate_professor', 'Associate Professor', 'TEACHING', 'UGC'),
    ('a0000000-0000-0000-0000-000000000003', 'assistant_professor', 'Assistant Professor', 'TEACHING', 'AICTE'),
    ('a0000000-0000-0000-0000-000000000004', 'lecturer', 'Lecturer', 'TEACHING', 'UGC'),
    ('a0000000-0000-0000-0000-000000000005', 'teacher', 'Teacher', 'TEACHING', 'NCTE'),
    ('a0000000-0000-0000-0000-000000000006', 'principal', 'Principal', 'TEACHING', 'NCTE'),
    ('a0000000-0000-0000-0000-000000000007', 'vice_principal', 'Vice Principal', 'TEACHING', 'NCTE'),
    ('a0000000-0000-0000-0000-000000000008', 'dean', 'Dean', 'TEACHING', 'UGC'),
    ('a0000000-0000-0000-0000-000000000009', 'hod', 'HOD', 'TEACHING', 'UGC'),
    ('a0000000-0000-0000-0000-000000000010', 'research_fellow', 'Research Fellow', 'TEACHING', 'UGC'),
    ('a0000000-0000-0000-0000-000000000011', 'lab_instructor', 'Lab Instructor', 'TEACHING', 'NONE'),
    ('a0000000-0000-0000-0000-000000000012', 'visiting_faculty', 'Visiting Faculty', 'TEACHING', 'UGC'),
    ('a0000000-0000-0000-0000-000000000013', 'guest_faculty', 'Guest Faculty', 'TEACHING', 'NONE'),
    ('a0000000-0000-0000-0000-000000000014', 'hr', 'HR', 'NON_TEACHING', 'NONE'),
    ('a0000000-0000-0000-0000-000000000015', 'accounts', 'Accounts', 'NON_TEACHING', 'NONE'),
    ('a0000000-0000-0000-0000-000000000016', 'placement_officer', 'Placement Officer', 'NON_TEACHING', 'NONE'),
    ('a0000000-0000-0000-0000-000000000017', 'librarian', 'Librarian', 'NON_TEACHING', 'NONE'),
    ('a0000000-0000-0000-0000-000000000018', 'lab_assistant', 'Lab Assistant', 'NON_TEACHING', 'NONE'),
    ('a0000000-0000-0000-0000-000000000019', 'it_support', 'IT Support', 'NON_TEACHING', 'NONE'),
    ('a0000000-0000-0000-0000-000000000020', 'student_counselor', 'Student Counselor', 'NON_TEACHING', 'NONE');
