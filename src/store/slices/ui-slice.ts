import { createSlice, type PayloadAction } from "@reduxjs/toolkit";

interface UiState {
  /** Desktop left-rail collapsed state, persists across route changes. */
  sidebarCollapsed: boolean;
  /** Global unread-message count, kept in Redux so the app shell badge and
   *  the Messages page always agree without prop drilling. */
  unreadMessageCount: number;
}

const initialState: UiState = {
  sidebarCollapsed: false,
  unreadMessageCount: 1,
};

const uiSlice = createSlice({
  name: "ui",
  initialState,
  reducers: {
    toggleSidebar(state) {
      state.sidebarCollapsed = !state.sidebarCollapsed;
    },
    setUnreadMessageCount(state, action: PayloadAction<number>) {
      state.unreadMessageCount = action.payload;
    },
  },
});

export const { toggleSidebar, setUnreadMessageCount } = uiSlice.actions;
export default uiSlice.reducer;
