import React from 'react';
import './brand-mark.css';

type BrandMarkProps = {
  className?: string;
};

/** Inline mark avoids browser caches pinning the previous orange 360 favicon. */
export function BrandMark({ className = '' }: BrandMarkProps) {
  return (
    <svg
      className={`obra360-brand-mark ${className}`.trim()}
      viewBox="0 0 64 64"
      aria-hidden="true"
      focusable="false"
      xmlns="http://www.w3.org/2000/svg"
    >
      <rect width="64" height="64" rx="14" fill="#132f40" />
      <path d="M15 47V23l17-8 17 8v24H37V33H27v14z" fill="#e38a45" />
      <path d="M29 22h6v6h-6z" fill="#fff" />
    </svg>
  );
}

