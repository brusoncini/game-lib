// Paisagem em pixels, com a mesma composição em cada renderização.
export function Scene() {
  let seed = 76;
  const rand = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
  const range = (n: number) => Array.from({ length: n }, (_, i) => i);
  function peak(y: number, h: number, color: string) {
    let noise = 0;
    return (
      <path
        fill={color}
        d={
          "M0 400 " +
          range(323)
            .map((x) => {
              noise = noise * 0.87 + (rand() - 0.5) * 5;
              return (
                "L" +
                x +
                " " +
                Math.round(
                  y +
                    h *
                      (Math.sin(x / 37 + 1.1) +
                        0.33 * Math.sin(x / 9) +
                        0.22 * Math.sin(x / 4)) +
                    noise,
                )
              );
            })
            .join(" ") +
          " V400Z"
        }
      />
    );
  }
  function tree(x: number, y: number, h: number, c: string) {
    return (
      <g key={x} fill={c} transform={`translate(${x} ${y}) scale(${h / 50})`}>
        <path d="M-1 0V-6H-11L-6-12H-10L-4-21H-8L-3-30H-5L0-50L5-30H3L8-21H4L10-12H6L11-6H1V0Z" />
      </g>
    );
  }
  return (
    <svg
      className="scene"
      viewBox="0 0 320 400"
      preserveAspectRatio="xMidYMid slice"
      shapeRendering="crispEdges"
      aria-hidden="true"
    >
      <defs>
        <linearGradient id="sky" x2="0" y2="1">
          <stop stopColor="#191540" />
          <stop offset=".26" stopColor="#6943b5" />
          <stop offset=".43" stopColor="#eb719c" />
          <stop offset=".55" stopColor="#ffb17a" />
          <stop offset="1" stopColor="#251852" />
        </linearGradient>
        <linearGradient id="lake" x2="0" y2="1">
          <stop stopColor="#fe997d" />
          <stop offset=".42" stopColor="#9449af" />
          <stop offset="1" stopColor="#161535" />
        </linearGradient>
      </defs>
      <path fill="url(#sky)" d="M0 0H320V400H0Z" />
      {range(155).map((i) => (
        <rect
          key={i}
          x={rand() * 320}
          y={rand() * 148}
          width={i % 8 ? 0.7 : 1.6}
          height={i % 8 ? 0.7 : 1.6}
          opacity={rand() * 0.8 + 0.2}
          fill="#ffe4e8"
        />
      ))}
      <path
        fill="#fffbef"
        d="M52 86l4-1 1-5 1 5 4 1-4 1-1 5-1-5ZM243 57l3-1 1-4 1 4 3 1-3 1-1 4-1-4Z"
      />
      <circle cx="178" cy="164" r="61" fill="#ff9391" opacity=".19" />
      <circle cx="178" cy="164" r="43" fill="#ffca95" opacity=".32" />
      <circle cx="178" cy="164" r="35" fill="#fff2b4" />
      {range(34).map((i) => (
        <rect
          key={i}
          fill="#ffabb1"
          opacity=".45"
          x={rand() * 320 - 20}
          y={110 + rand() * 70}
          width={rand() * 64}
          height={1 + rand() * 2}
        />
      ))}
      {peak(187, -21, "#a15092")}
      {peak(205, -24, "#683585")}
      {peak(221, -24, "#402770")}
      <path d="M0 234H320V400H0Z" fill="url(#lake)" />
      {range(150).map((i) => (
        <rect
          key={i}
          fill={i % 2 ? "#ffc283" : "#fff5b2"}
          x={174 + (rand() - 0.5) * (35 + i / 2)}
          y={234 + rand() * 70}
          width={rand() * 17}
          height=".9"
          opacity={rand() * 0.8}
        />
      ))}
      <path
        fill="#32205e"
        d="M0 228L92 199L137 238H0ZM320 186L256 225L212 242H320Z"
      />
      <g fill="#261949">
        <path d="M63 216V162H60L70 139V124H68V122H72V139L82 162H79V180H87V149H84L92 125L100 149H98V166H108V149H106L114 133L122 149H120V228Z" />
        <path fill="#ff9090" d="M71 124l19 4-19 4Z" />
        <path
          fill="#ffd78c"
          d="M69 166h3v7h-3ZM91 153h2v6h-2ZM113 159h2v5h-2ZM82 189h4v7h-4Z"
        />
      </g>
      {range(74).map((i) =>
        tree(
          i * 5,
          Math.round(265 - 40 * Math.cos(i / 10)),
          12 + rand() * 37,
          "#211848",
        ),
      )}
      <path fill="#171332" d="M0 200L110 274L150 289L208 273L320 222V400H0Z" />
      {range(36).map((i) =>
        tree(i * 10, 295, Math.abs(i - 16) * (4 + rand() * 6), "#15122e"),
      )}
    </svg>
  );
}
