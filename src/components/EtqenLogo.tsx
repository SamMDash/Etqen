import React from 'react';

interface EtqenLogoProps {
  className?: string;
}

export const EtqenLogo: React.FC<EtqenLogoProps> = ({ className = 'w-8 h-8' }) => (
  <svg
    viewBox="0 0 108 108"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
    className={className}
    aria-hidden="true"
  >
    <rect width="108" height="108" rx="24" fill="#174B3D" />
    <path
      d="M23,24h62a7,7 0,0 1,7 7v49a7,7 0,0 1,-7 7h-62a7,7 0,0 1,-7 -7v-49a7,7 0,0 1,7 -7z"
      fill="#D7B45A"
    />
    <path d="M23,31h62v49h-62z" fill="#174B3D" />
    <path d="M31,15h6v18h-6zM71,15h6v18h-6z" fill="#D7B45A" />
    <path
      d="M29,42h10v9h-10zM45,42h10v9h-10zM61,42h10v9h-10zM29,57h10v9h-10zM45,57h10v9h-10zM61,57h10v9h-10z"
      fill="#F5F0DF"
    />
    <path d="M45,72h10v7h-10zM61,72h10v7h-10z" fill="#D7B45A" />
  </svg>
);
