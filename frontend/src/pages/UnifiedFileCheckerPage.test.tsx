import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { vi } from 'vitest';
import { UnifiedFileCheckerPage } from '@/pages/UnifiedFileCheckerPage';
import { api } from '@/lib/api';

describe('UnifiedFileCheckerPage', () => {
  it('lets users drop File A and File B immediately on a single workspace screen', async () => {
    vi.spyOn(api, 'listAssignments').mockResolvedValueOnce([]);
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });

    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter initialEntries={['/check']}>
          <Routes>
            <Route path="/check" element={<UnifiedFileCheckerPage />} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>
    );

    expect(await screen.findByText(/1\. File A — Assignment Brief/i)).toBeInTheDocument();
    expect(screen.getByText(/2\. File B — Your Submission/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Compare File A vs File B/i })).toBeDisabled();
  });
});
