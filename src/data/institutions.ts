import type { Institution } from "@/types";

export const institutions: Institution[] = [
  {
    id: "inst-konkan",
    displayName: "Konkan Institute of Engineering",
    institutionType: "Engineering College",
    city: "Ratnagiri",
    state: "Maharashtra",
    verified: true,
    logoInitial: "K",
  },
  {
    id: "inst-xaviers",
    displayName: "St. Xavier's International School",
    institutionType: "International School",
    city: "Bengaluru",
    state: "Karnataka",
    verified: true,
    logoInitial: "X",
  },
  {
    id: "inst-sunrise-nursing",
    displayName: "Sunrise College of Nursing",
    institutionType: "Nursing College",
    city: "Pune",
    state: "Maharashtra",
    verified: true,
    logoInitial: "S",
  },
  {
    id: "inst-crest-poly",
    displayName: "Crest Polytechnic",
    institutionType: "Polytechnic",
    city: "Nagpur",
    state: "Maharashtra",
    verified: false,
    logoInitial: "C",
  },
];
