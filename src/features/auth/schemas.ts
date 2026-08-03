import { z } from "zod";

export const loginSchema = z.object({
  email: z.string().min(1, "Email is required").email("Enter a valid email address"),
  password: z.string().min(1, "Password is required"),
});

export type LoginValues = z.infer<typeof loginSchema>;

export const INSTITUTION_TYPES = [
  { value: "SCHOOL", label: "School" },
  { value: "COLLEGE", label: "College" },
  { value: "UNIVERSITY", label: "University" },
  { value: "ENGINEERING_COLLEGE", label: "Engineering College" },
  { value: "MEDICAL_COLLEGE", label: "Medical College" },
  { value: "NURSING_COLLEGE", label: "Nursing College" },
  { value: "POLYTECHNIC", label: "Polytechnic" },
  { value: "COACHING_INSTITUTE", label: "Coaching Institute" },
  { value: "INTERNATIONAL_SCHOOL", label: "International School" },
  { value: "EDTECH_COMPANY", label: "EdTech Company" },
  { value: "RESEARCH_INSTITUTE", label: "Research Institute" },
  { value: "NGO", label: "NGO" },
  { value: "TRAINING_CENTER", label: "Training Center" },
] as const;

export const signupSchema = z
  .object({
    role: z.enum(["candidate", "institution_admin"]),
    fullName: z.string().min(2, "Enter your full name"),
    email: z.string().min(1, "Email is required").email("Enter a valid email address"),
    password: z.string().min(8, "Password must be at least 8 characters"),
    institutionName: z.string().optional(),
    institutionType: z.string().optional(),
    agreeToTerms: z.literal(true, {
      message: "You must agree to the Terms and Privacy Policy",
    }),
  })
  .strict()
  .superRefine((values, ctx) => {
    if (values.role !== "institution_admin") return;
    if (!values.institutionName?.trim()) {
      ctx.addIssue({
        code: "custom",
        path: ["institutionName"],
        message: "Institution name is required",
      });
    }
    if (!values.institutionType) {
      ctx.addIssue({
        code: "custom",
        path: ["institutionType"],
        message: "Institution type is required",
      });
    }
  });

export type SignupValues = z.infer<typeof signupSchema>;
