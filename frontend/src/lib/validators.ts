import { z } from 'zod';

/** E.164 (international) phone number — same regex as the backend. */
export const phoneSchema = z
  .string()
  .regex(/^\+?[1-9]\d{7,14}$/, 'Enter a valid international phone number');

export const otpSchema = z
  .string()
  .regex(/^\d{4,8}$/, 'Enter the 6-digit code from your SMS');

export const emailSchema = z.string().email().optional().or(z.literal('').transform(() => undefined));

export const roleSchema = z.enum(['JOBSEEKER', 'EMPLOYER']);

export const loginSchema = z.object({
  phone: phoneSchema,
});

export const otpVerifySchema = z.object({
  code: otpSchema,
});

export const registerSchema = z.object({
  phone: phoneSchema,
  fullName: z.string().min(2, 'Please enter your full name').max(120),
  email: emailSchema,
  role: roleSchema,
});

export const jobseekerProfileSchema = z.object({
  headline: z.string().max(160).optional().or(z.literal('').transform(() => undefined)),
  bio: z.string().max(5000).optional().or(z.literal('').transform(() => undefined)),
  skills: z.string().optional(),
  experienceYears: z.coerce.number().int().min(0).max(60).optional(),
  city: z.string().max(120).optional().or(z.literal('').transform(() => undefined)),
  preferredRadiusKm: z.coerce.number().int().min(1).max(200).optional(),
  expectedSalaryMin: z.coerce.number().min(0).optional(),
  expectedSalaryMax: z.coerce.number().min(0).optional(),
  availability: z.enum(['IMMEDIATE', 'WITHIN_15_DAYS', 'WITHIN_30_DAYS', 'FLEXIBLE']).optional(),
  languages: z.string().optional(),
});

export const employerProfileSchema = z.object({
  companyName: z.string().min(2).max(200),
  industry: z.string().max(120).optional().or(z.literal('').transform(() => undefined)),
  companySize: z.enum(['SOLO', 'SMALL', 'MEDIUM', 'LARGE', 'ENTERPRISE']).optional(),
  website: z.string().url().max(255).optional().or(z.literal('').transform(() => undefined)),
  description: z.string().max(5000).optional().or(z.literal('').transform(() => undefined)),
  city: z.string().max(120).optional().or(z.literal('').transform(() => undefined)),
});

export const jobUpsertSchema = z
  .object({
    title: z.string().min(3).max(200),
    description: z.string().min(20).max(20_000),
    responsibilities: z.string().max(10_000).optional().or(z.literal('').transform(() => undefined)),
    requirements: z.string().max(10_000).optional().or(z.literal('').transform(() => undefined)),
    skills: z.string().optional(),
    jobType: z.enum(['FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP', 'GIG', 'FREELANCE']),
    workMode: z.enum(['ONSITE', 'REMOTE', 'HYBRID']),
    experienceMin: z.coerce.number().int().min(0).max(50).optional(),
    experienceMax: z.coerce.number().int().min(0).max(50).optional(),
    salaryMin: z.coerce.number().min(0).optional(),
    salaryMax: z.coerce.number().min(0).optional(),
    salaryPeriod: z.enum(['HOURLY', 'DAILY', 'MONTHLY', 'YEARLY']).default('MONTHLY'),
    currency: z.string().length(3).default('INR'),
    latitude: z.coerce.number().min(-90).max(90),
    longitude: z.coerce.number().min(-180).max(180),
    address: z.string().max(500).optional().or(z.literal('').transform(() => undefined)),
    city: z.string().max(120).optional().or(z.literal('').transform(() => undefined)),
    vacancies: z.coerce.number().int().min(1).max(99).default(1),
  })
  .refine((d) => d.salaryMin == null || d.salaryMax == null || d.salaryMax >= d.salaryMin, {
    message: 'Maximum salary must be greater than or equal to minimum',
    path: ['salaryMax'],
  })
  .refine((d) => d.experienceMin == null || d.experienceMax == null || d.experienceMax >= d.experienceMin, {
    message: 'Maximum experience must be greater than or equal to minimum',
    path: ['experienceMax'],
  });

export const applyFormSchema = z.object({
  coverLetter: z.string().max(5000).optional().or(z.literal('').transform(() => undefined)),
  expectedSalary: z.coerce.number().min(0).optional(),
});
