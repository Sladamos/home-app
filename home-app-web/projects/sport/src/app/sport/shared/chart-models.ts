export interface ChartPoint {
  readonly x: number;
  readonly y: number;
  readonly label: string;
}

export interface ChartSeries {
  readonly name: string;
  readonly colour: string;
  readonly points: readonly ChartPoint[];
  readonly dots: boolean;
}

export interface ChartBar {
  readonly label: string;
  readonly value: number;
  readonly title: string;
}

export interface ChartTick {
  readonly value: number;
  readonly position: number;
  readonly label: string;
}

export interface ChartPart {
  readonly value: number;
  readonly colour: string;
}

export interface ChartStack {
  readonly label: string;
  readonly lines: readonly string[];
  readonly parts: readonly ChartPart[];
}
