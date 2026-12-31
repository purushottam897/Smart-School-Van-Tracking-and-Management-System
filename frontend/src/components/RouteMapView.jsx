import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { Crosshair, Maximize2, Layers, AlertTriangle } from 'lucide-react';

function escapeHtml(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

function formatDistance(meters) {
  if (meters == null || Number.isNaN(Number(meters))) return null;
  const m = Number(meters);
  return m >= 1000 ? `${(m / 1000).toFixed(2)} km` : `${Math.round(m)} m`;
}

function formatDuration(seconds) {
  if (seconds == null || Number.isNaN(Number(seconds))) return null;
  const mins = Math.max(1, Math.round(Number(seconds) / 60));
  if (mins >= 60) {
    const h = Math.floor(mins / 60);
    const rem = mins % 60;
    return rem > 0 ? `${h} hr ${rem} min` : `${h} hr`;
  }
  return `${mins} min`;
}

/** Decodes a Google Routes API encoded polyline into [[lat, lng], ...] pairs. */
function decodeGooglePolyline(encoded) {
  const points = [];
  let index = 0;
  let lat = 0;
  let lng = 0;
  while (index < encoded.length) {
    let shift = 0;
    let result = 0;
    let b;
    do {
      b = encoded.charCodeAt(index++) - 63;
      result |= (b & 0x1f) << shift;
      shift += 5;
    } while (b >= 0x20);
    lat += (result & 1) ? ~(result >> 1) : (result >> 1);

    shift = 0;
    result = 0;
    do {
      b = encoded.charCodeAt(index++) - 63;
      result |= (b & 0x1f) << shift;
      shift += 5;
    } while (b >= 0x20);
    lng += (result & 1) ? ~(result >> 1) : (result >> 1);
    points.push([lat / 1e5, lng / 1e5]);
  }
  return points;
}

const TILE_LAYERS = {
  street: {
    label: 'Street',
    url: 'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
    attribution: '&copy; OpenStreetMap contributors',
    maxZoom: 19,
  },
  light: {
    label: 'Light',
    url: 'https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png',
    attribution: '&copy; OpenStreetMap contributors &copy; CARTO',
    maxZoom: 20,
  },
  satellite: {
    label: 'Satellite',
    url: 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',
    attribution: 'Tiles &copy; Esri',
    maxZoom: 19,
  },
};

function createStopDivIcon(stopType, stopOrder, offsetX = 0) {
  const palette = {
    ORIGIN: { fill: '#0f2439', stroke: '#f59e0b' },
    PICKUP: { fill: '#d97706', stroke: '#091522' },
    DROPOFF: { fill: '#0369a1', stroke: '#ffffff' },
    SCHOOL: { fill: '#047857', stroke: '#091522' },
  };
  const colors = palette[stopType] || palette.PICKUP;
  const label = escapeHtml(String(stopOrder ?? ''));
  const isSchool = stopType === 'SCHOOL';
  const w = isSchool ? 40 : 36;
  const h = isSchool ? 48 : 44;

  const svg = isSchool
    ? `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 40 48">
         <path d="M20 2C10.1 2 2 10.1 2 20c0 12.6 18 26 18 26s18-13.4 18-26C38 10.1 29.9 2 20 2z" fill="${colors.fill}" stroke="${colors.stroke}" stroke-width="2"/>
         <rect x="9" y="11" width="22" height="18" rx="4" fill="#ffffff"/>
         <text x="20" y="24" text-anchor="middle" font-family="Arial,sans-serif" font-size="13" font-weight="800" fill="${colors.fill}">${label}</text>
       </svg>`
    : stopType === 'ORIGIN'
      ? `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 38 46">
           <path d="M19 2C9.6 2 2 9.6 2 19c0 12 17 25 17 25s17-13 17-25C36 9.6 28.4 2 19 2z" fill="${colors.fill}" stroke="${colors.stroke}" stroke-width="2.5"/>
           <text x="19" y="23" text-anchor="middle" font-family="Arial,sans-serif" font-size="13" font-weight="800" fill="#ffffff">${label}</text>
         </svg>`
      : `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 36 44">
           <path d="M18 2C9.2 2 2 9.2 2 18c0 11.4 16 24 16 24s16-12.6 16-24C34 9.2 26.8 2 18 2z" fill="${colors.fill}" stroke="${colors.stroke}" stroke-width="2"/>
           <circle cx="18" cy="18" r="10" fill="#ffffff"/>
           <text x="18" y="22" text-anchor="middle" font-family="Arial,sans-serif" font-size="12" font-weight="800" fill="#091522">${label}</text>
         </svg>`;

  return L.divIcon({
    className: 'svt-map-pin',
    html: svg,
    iconSize: [w, h],
    iconAnchor: [w / 2 - offsetX, h - 2],
    popupAnchor: [offsetX, -(h - 6)],
  });
}

function createVanDivIcon(headingDeg = null) {
  const rotation = headingDeg != null && Number.isFinite(Number(headingDeg)) ? Number(headingDeg) : 0;
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="46" height="46" viewBox="0 0 46 46">
    <circle cx="23" cy="23" r="21" fill="#091522" fill-opacity="0.22"/>
    <g transform="rotate(${rotation} 23 23)">
      <circle cx="23" cy="23" r="16" fill="#f59e0b" stroke="#091522" stroke-width="3"/>
      <path d="M23 11 L29 22 L23 19 L17 22 Z" fill="#091522"/>
      <rect x="16" y="22" width="14" height="10" rx="2.5" fill="#091522"/>
      <rect x="18" y="24" width="10" height="4" rx="1" fill="#fef3c7"/>
    </g>
  </svg>`;
  return L.divIcon({
    className: 'svt-map-pin svt-van-pin',
    html: svg,
    iconSize: [46, 46],
    iconAnchor: [23, 23],
    popupAnchor: [0, -22],
  });
}

/**
 * Interactive OpenStreetMap + Leaflet + OSRM navigation map (no API key or billing required).
 * - Real street, light, and satellite map tiles with landmarks and road names.
 * - Real road-following route geometry via backend Google encodedPolyline (when present)
 *   or public OSRM driving router (router.project-osrm.org). Never draws straight lines.
 * - Distinct numbered markers per stop type with HTML-escaped popups showing stop details,
 *   assigned students, and live WebSocket ETA.
 * - Updates the live van marker in place via setLatLng/setIcon without recreating the map.
 */
export default function RouteMapView({
  stops = [],
  encodedPolyline = null,
  stopEtas = [],
  liveLocation = null,
  height = 460,
  onRoadSummary = null,
}) {
  const containerRef = useRef(null);
  const mapRef = useRef(null);
  const tileLayerRef = useRef(null);
  const markersLayerRef = useRef(null);
  const routeLayerRef = useRef(null);
  const vanMarkerRef = useRef(null);
  const boundsRef = useRef(null);
  const latestEtasRef = useRef(stopEtas);
  const legEstimatesRef = useRef(new Map());
  const fittedRef = useRef(false);

  const [mapReady, setMapReady] = useState(false);
  const [layerKey, setLayerKey] = useState('street');
  const [routeWarning, setRouteWarning] = useState('');
  const [routeSource, setRouteSource] = useState('');

  latestEtasRef.current = stopEtas;

  const validStops = useMemo(
    () =>
      (stops || [])
        .filter((s) => s.latitude != null && s.longitude != null)
        .map((s) => ({
          ...s,
          latNum: Number(s.latitude),
          lngNum: Number(s.longitude),
        }))
        .filter((s) => Number.isFinite(s.latNum) && Number.isFinite(s.lngNum)),
    [stops]
  );

  const stopsSignature = useMemo(
    () =>
      validStops
        .map((s) => `${s.id ?? s.stopOrder}:${s.stopOrder}:${s.stopType}:${s.latNum}:${s.lngNum}:${s.stopName}`)
        .join('|'),
    [validStops]
  );

  // 1. Initialize Leaflet map ONCE (never recreated on live GPS updates)
  useEffect(() => {
    if (!containerRef.current || mapRef.current) return undefined;
    const initialCenter =
      validStops.length > 0
        ? [validStops[0].latNum, validStops[0].lngNum]
        : liveLocation && Number.isFinite(Number(liveLocation.lat))
          ? [Number(liveLocation.lat), Number(liveLocation.lng)]
          : null;

    if (!initialCenter) return undefined;

    const map = L.map(containerRef.current, {
      center: initialCenter,
      zoom: 13,
      zoomControl: true,
      scrollWheelZoom: true,
    });

    const tileCfg = TILE_LAYERS[layerKey];
    tileLayerRef.current = L.tileLayer(tileCfg.url, {
      attribution: tileCfg.attribution,
      maxZoom: tileCfg.maxZoom,
    }).addTo(map);

    routeLayerRef.current = L.layerGroup().addTo(map);
    markersLayerRef.current = L.layerGroup().addTo(map);
    mapRef.current = map;
    setMapReady(true);

    const resizeObserver = new ResizeObserver(() => {
      map.invalidateSize();
    });
    resizeObserver.observe(containerRef.current);

    return () => {
      resizeObserver.disconnect();
      map.remove();
      mapRef.current = null;
      tileLayerRef.current = null;
      routeLayerRef.current = null;
      markersLayerRef.current = null;
      vanMarkerRef.current = null;
      setMapReady(false);
    };
  }, [validStops.length > 0 || Boolean(liveLocation)]); // eslint-disable-line react-hooks/exhaustive-deps

  // 2. Switch map tile layer (Street / Light / Satellite) without recreating the map
  useEffect(() => {
    if (!mapReady || !mapRef.current) return;
    if (tileLayerRef.current) {
      mapRef.current.removeLayer(tileLayerRef.current);
    }
    const cfg = TILE_LAYERS[layerKey] || TILE_LAYERS.street;
    tileLayerRef.current = L.tileLayer(cfg.url, {
      attribution: cfg.attribution,
      maxZoom: cfg.maxZoom,
    }).addTo(mapRef.current);
  }, [layerKey, mapReady]);

  // Build fresh HTML-escaped popup content reading live WebSocket ETA
  const buildStopPopupHtml = useCallback((stop) => {
    const eta = (latestEtasRef.current || []).find((e) => e.routeStopId === stop.id) || null;
    const legEst = legEstimatesRef.current.get(stop.stopOrder) || null;
    const typeLabel = escapeHtml(stop.stopType || 'STOP');

    const assigned =
      Array.isArray(stop.assignedStudents) && stop.assignedStudents.length > 0
        ? stop.assignedStudents.map(escapeHtml).join(', ')
        : stop.stopType === 'ORIGIN'
          ? 'Route depot / starting point'
          : stop.stopType === 'SCHOOL'
            ? 'Final school destination'
            : 'No student listed for this viewer';

    let etaHtml = '<div style="color:#64748b;font-size:12px;">Live ETA updates when the ride starts.</div>';
    if (eta) {
      const dist = formatDistance(eta.remainingDistanceMeters) ?? '—';
      const dur = formatDuration(eta.estimatedDurationSeconds) ?? '—';
      const delay =
        eta.trafficDelaySeconds != null && eta.trafficDelaySeconds > 60
          ? ` (+${Math.round(eta.trafficDelaySeconds / 60)} min traffic)`
          : '';
      const arrival = eta.estimatedArrivalAt
        ? new Date(eta.estimatedArrivalAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
        : '';
      etaHtml = `
        <div style="margin-top:6px;padding:6px 8px;background:#fef3c7;border-radius:6px;font-size:12px;color:#78350f;">
          <strong>ETA:</strong> ~${escapeHtml(dur)}${escapeHtml(delay)} ${arrival ? `(${escapeHtml(arrival)})` : ''}<br/>
          <strong>Distance remaining:</strong> ${escapeHtml(dist)}<br/>
          <strong>Status:</strong> ${escapeHtml(eta.stopStatus || 'UPCOMING')} · <em>${escapeHtml(eta.source || '')}</em>
        </div>`;
    } else if (legEst) {
      etaHtml = `
        <div style="margin-top:6px;padding:6px 8px;background:#e0f2fe;border-radius:6px;font-size:12px;color:#0369a1;">
          <strong>Road leg estimate:</strong> ~${escapeHtml(formatDuration(legEst.duration))} (${escapeHtml(formatDistance(legEst.distance))})<br/>
          <em>OSRM road network (no live traffic)</em>
        </div>`;
    }

    return `
      <div style="min-width:210px;max-width:270px;font-family:system-ui,-apple-system,sans-serif;line-height:1.4;color:#091522;">
        <div style="display:flex;align-items:center;gap:6px;margin-bottom:4px;">
          <span style="display:inline-block;padding:1px 7px;border-radius:999px;background:#0f2439;color:#fff;font-size:11px;font-weight:700;">Stop ${escapeHtml(stop.stopOrder)}</span>
          <span style="display:inline-block;padding:1px 7px;border-radius:999px;background:#f1f5f9;color:#334155;font-size:10px;font-weight:700;">${typeLabel}</span>
        </div>
        <div style="font-size:14px;font-weight:700;">${escapeHtml(stop.stopName)}</div>
        <div style="font-size:12px;color:#475569;margin-top:2px;">${escapeHtml(stop.address)}</div>
        <div style="font-size:12px;margin-top:6px;"><strong>Assigned Student(s):</strong> ${assigned}</div>
        ${etaHtml}
      </div>`;
  }, []);

  // 3. Draw numbered stop markers + road-following polyline (backend polyline OR OSRM driving route)
  useEffect(() => {
    if (!mapReady || !mapRef.current || !markersLayerRef.current || !routeLayerRef.current) return undefined;
    const map = mapRef.current;
    markersLayerRef.current.clearLayers();
    routeLayerRef.current.clearLayers();
    legEstimatesRef.current = new Map();
    setRouteWarning('');
    setRouteSource('');

    const allPoints = [];

    // Offset stacked sibling markers at identical coordinates slightly so every stop pin stays clickable
    const coordCount = new Map();
    validStops.forEach((stop) => {
      const key = `${stop.latNum.toFixed(5)},${stop.lngNum.toFixed(5)}`;
      const seen = coordCount.get(key) || 0;
      coordCount.set(key, seen + 1);
      const offsetX = seen === 0 ? 0 : seen % 2 === 1 ? 14 : -14;

      allPoints.push([stop.latNum, stop.lngNum]);
      const marker = L.marker([stop.latNum, stop.lngNum], {
        icon: createStopDivIcon(stop.stopType, stop.stopOrder, offsetX),
        zIndexOffset: stop.stopType === 'SCHOOL' ? 300 : 200,
        title: `Stop ${stop.stopOrder}: ${stop.stopName}`,
      });
      marker.bindPopup(() => buildStopPopupHtml(stop), { maxWidth: 290 });
      marker.addTo(markersLayerRef.current);
    });

    const fitPoints = (pts) => {
      if (!pts.length) return;
      const bounds = L.latLngBounds(pts);
      boundsRef.current = bounds;
      map.fitBounds(bounds, { padding: [54, 54], maxZoom: 16 });
      fittedRef.current = true;
    };

    // Priority 1: Backend Google Routes API encodedPolyline (if ever configured)
    if (encodedPolyline) {
      const decoded = decodeGooglePolyline(encodedPolyline);
      if (decoded.length > 1) {
        L.polyline(decoded, { color: '#0f2439', weight: 5, opacity: 0.92 }).addTo(routeLayerRef.current);
        setRouteSource('Google Routes API');
        fitPoints([...allPoints, ...decoded]);
        return undefined;
      }
    }

    // Priority 2: Real road-following route from public OSRM driving router (zero straight lines!)
    if (validStops.length < 2) {
      fitPoints(allPoints);
      return undefined;
    }

    // Deduplicate consecutive identical coordinates so OSRM returns clean road legs
    const uniqueStops = [];
    validStops.forEach((s) => {
      const prev = uniqueStops[uniqueStops.length - 1];
      if (!prev || Math.abs(prev.latNum - s.latNum) > 1e-5 || Math.abs(prev.lngNum - s.lngNum) > 1e-5) {
        uniqueStops.push(s);
      }
    });

    if (uniqueStops.length < 2) {
      fitPoints(allPoints);
      return undefined;
    }

    const controller = new AbortController();
    const coordParam = uniqueStops.map((s) => `${s.lngNum},${s.latNum}`).join(';');
    const url = `https://router.project-osrm.org/route/v1/driving/${coordParam}?overview=full&geometries=geojson&steps=false`;

    fetch(url, { signal: controller.signal })
      .then((res) => {
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        return res.json();
      })
      .then((data) => {
        if (controller.signal.aborted) return;
        const route = data?.routes?.[0];
        const coords = route?.geometry?.coordinates;
        if (data?.code === 'Ok' && Array.isArray(coords) && coords.length > 1) {
          const latLngs = coords.map(([lng, lat]) => [lat, lng]);
          L.polyline(latLngs, { color: '#0f2439', weight: 5, opacity: 0.92, lineJoin: 'round' }).addTo(routeLayerRef.current);
          L.polyline(latLngs, { color: '#f59e0b', weight: 2, opacity: 0.7, dashArray: '10 12' }).addTo(routeLayerRef.current);

          (route.legs || []).forEach((leg, i) => {
            const targetStop = uniqueStops[i + 1];
            if (targetStop) {
              legEstimatesRef.current.set(targetStop.stopOrder, {
                distance: leg.distance,
                duration: leg.duration,
              });
            }
          });

          setRouteSource('OSRM Road Network (no live traffic)');
          if (onRoadSummary && route.distance > 0) {
            onRoadSummary({
              distanceMeters: Math.round(route.distance),
              durationSeconds: Math.round(route.duration),
              trafficAware: false,
              source: 'OSRM_ROAD_ESTIMATE',
            });
          }
          fitPoints([...allPoints, ...latLngs]);
        } else {
          setRouteWarning('Road-following route could not be generated by OSRM. Stop markers are shown at their real database locations.');
          fitPoints(allPoints);
        }
      })
      .catch((err) => {
        if (err.name === 'AbortError') return;
        setRouteWarning('OSRM road routing service is temporarily unreachable. Stop markers are shown at their real database locations (no straight fallback line drawn).');
        fitPoints(allPoints);
      });

    return () => controller.abort();
  }, [mapReady, stopsSignature, encodedPolyline, buildStopPopupHtml, validStops, onRoadSummary]);

  // 4. Update live van marker smoothly in place — never recreates the map!
  useEffect(() => {
    if (!mapReady || !mapRef.current) return;
    if (!liveLocation || !Number.isFinite(Number(liveLocation.lat)) || !Number.isFinite(Number(liveLocation.lng))) {
      if (vanMarkerRef.current) {
        mapRef.current.removeLayer(vanMarkerRef.current);
        vanMarkerRef.current = null;
      }
      return;
    }

    const pos = [Number(liveLocation.lat), Number(liveLocation.lng)];
    const icon = createVanDivIcon(liveLocation.headingDeg);

    if (!vanMarkerRef.current) {
      vanMarkerRef.current = L.marker(pos, { icon, zIndexOffset: 600, title: 'School Van (Live GPS)' })
        .addTo(mapRef.current)
        .bindPopup(() => {
          const speedText =
            liveLocation.speedMps != null && Number.isFinite(Number(liveLocation.speedMps))
              ? `${(Number(liveLocation.speedMps) * 3.6).toFixed(1)} km/h`
              : 'N/A';
          return `<div style="font-family:system-ui,sans-serif;color:#091522;line-height:1.4;">
            <strong style="color:#b45309;">Live School Van</strong><br/>
            <span style="font-size:12px;">Lat: ${escapeHtml(pos[0].toFixed(5))}, Lng: ${escapeHtml(pos[1].toFixed(5))}</span><br/>
            <span style="font-size:12px;">Speed: ${escapeHtml(speedText)}</span>
          </div>`;
        });
      if (!fittedRef.current && boundsRef.current) {
        boundsRef.current.extend(pos);
        mapRef.current.fitBounds(boundsRef.current, { padding: [54, 54], maxZoom: 16 });
      }
    } else {
      vanMarkerRef.current.setLatLng(pos);
      vanMarkerRef.current.setIcon(icon);
    }
  }, [mapReady, liveLocation]);

  const handleRecenterVan = () => {
    if (!mapRef.current || !liveLocation) return;
    const lat = Number(liveLocation.lat);
    const lng = Number(liveLocation.lng);
    if (!Number.isFinite(lat) || !Number.isFinite(lng)) return;
    mapRef.current.flyTo([lat, lng], Math.max(mapRef.current.getZoom(), 15), { duration: 0.6 });
  };

  const handleFitAllStops = () => {
    if (!mapRef.current || !boundsRef.current || !boundsRef.current.isValid()) return;
    mapRef.current.fitBounds(boundsRef.current, { padding: [54, 54], maxZoom: 16 });
  };

  const cycleLayer = () => {
    const keys = Object.keys(TILE_LAYERS);
    const next = keys[(keys.indexOf(layerKey) + 1) % keys.length];
    setLayerKey(next);
  };

  if (validStops.length === 0 && !liveLocation) {
    return (
      <div className="map-fallback-panel" style={{ minBlockSize: `${height}px` }}>
        <h3>No Route Coordinates in Database</h3>
        <p className="muted">
          Assign stops with valid latitude and longitude to display the road-following map route.
        </p>
      </div>
    );
  }

  return (
    <div className="gmap-shell">
      {routeWarning && (
        <div className="alert alert-warn" role="status">
          <AlertTriangle size={16} />
          <span>{routeWarning}</span>
        </div>
      )}

      <div className="gmap-frame" style={{ blockSize: `${height}px` }}>
        <div ref={containerRef} className="gmap-canvas" />

        <div className="gmap-controls" aria-label="Map controls">
          <button
            type="button"
            className="gmap-ctrl-btn"
            onClick={cycleLayer}
            title="Switch map layer (Street / Light / Satellite)"
          >
            <Layers size={15} />
            <span>{TILE_LAYERS[layerKey].label}</span>
          </button>
          <button
            type="button"
            className="gmap-ctrl-btn"
            onClick={handleFitAllStops}
            title="Fit all route stops in view"
          >
            <Maximize2 size={15} />
            <span>Fit Route</span>
          </button>
          <button
            type="button"
            className="gmap-ctrl-btn gmap-ctrl-primary"
            onClick={handleRecenterVan}
            disabled={!liveLocation}
            title={liveLocation ? 'Recenter map on live school van' : 'Start ride with GPS to recenter on van'}
          >
            <Crosshair size={15} />
            <span>Recenter Van</span>
          </button>
        </div>

        <div className="gmap-legend" aria-label="Marker legend">
          <span><i className="gmap-dot" style={{ background: '#0f2439' }} /> Origin</span>
          <span><i className="gmap-dot" style={{ background: '#d97706' }} /> Pickup</span>
          <span><i className="gmap-dot" style={{ background: '#0369a1' }} /> Drop-off</span>
          <span><i className="gmap-dot" style={{ background: '#047857' }} /> School</span>
          <span><i className="gmap-dot" style={{ background: '#f59e0b', outline: '2px solid #091522' }} /> Live Van</span>
          {routeSource && <span className="muted" style={{ fontSize: '0.7rem' }}>· {routeSource}</span>}
        </div>
      </div>
    </div>
  );
}
