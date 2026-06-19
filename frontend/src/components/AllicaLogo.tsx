interface AllicaLogoProps {
  height?: number
}

/**
 * Allica Bank brand lockup, rendered as inline SVG so it stays crisp at any size.
 *
 * NOTE: this is a clean, original placeholder mark — replace it with the official
 * Allica Bank logo asset when available (drop the file in and swap this component).
 */
export function AllicaLogo({ height = 40 }: AllicaLogoProps) {
  return (
    <svg
      height={height}
      viewBox="0 0 220 48"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      role="img"
      aria-label="Allica Bank"
    >
      <rect x="0" y="2" width="44" height="44" rx="12" fill="#1565c0" />
      <rect x="12" y="26" width="5" height="10" rx="2.5" fill="#ffffff" />
      <rect x="19.5" y="20" width="5" height="16" rx="2.5" fill="#ffffff" />
      <rect x="27" y="14" width="5" height="22" rx="2.5" fill="#ffffff" />
      <text
        x="56"
        y="27"
        fontFamily="Roboto, Helvetica, Arial, sans-serif"
        fontSize="25"
        fontWeight="700"
        fill="#0d3c75"
      >
        Allica
      </text>
      <text
        x="57"
        y="42"
        fontFamily="Roboto, Helvetica, Arial, sans-serif"
        fontSize="11"
        fontWeight="600"
        letterSpacing="3.5"
        fill="#5f6b7a"
      >
        BANK
      </text>
    </svg>
  )
}
